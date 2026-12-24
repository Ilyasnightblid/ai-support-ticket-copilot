package com.ilyas.copilot.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ilyas.copilot.config.AiProperties;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/** Anthropic Messages API with structured output, so the answer always follows the schema. */
public class AnthropicClient implements LlmClient {

    private static final String DEFAULT_MODEL = "claude-haiku-5-5";
    private static final String API_VERSION = "2026-10-21";
    private static final String SCHEMA = """
            {"type":"object",
             "properties":{
               "category":{"type":"string","enum":["ACCOUNT_ACCESS","BILLING","BUG","NETWORK","HARDWARE",
                           "FEATURE_REQUEST","GENERAL"]},
               "priority":{"type":"string","enum":["LOW","MEDIUM","HIGH","CRITICAL"]},
               "summary":{"type":"string"},
               "draftReply":{"type":"string"}},
             "required":["category","priority","summary","draftReply"],
             "additionalProperties":false}
            """;

    private final RestClient http;
    private final String model;
    private final JsonNode schema;

    public AnthropicClient(RestClient.Builder builder, AiProperties.Llm llm, ObjectMapper mapper) {
        this.model = llm.model() == null || llm.model().isBlank() ? DEFAULT_MODEL : llm.model();
        String baseUrl = llm.baseUrl() == null || llm.baseUrl().isBlank()
                ? "https://api.anthropic.com" : llm.baseUrl();
        this.http = builder.baseUrl(baseUrl)
                .defaultHeader("x-api-key", llm.apiKey())
                .defaultHeader("anthropic-version", API_VERSION)
                .build();
        try {
            this.schema = mapper.readTree(SCHEMA);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public String complete(String instructions, String input) {
        JsonNode response = http.post().uri("/v1/messages")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "model", model,
                        "max_tokens", 2000,
                        "system", instructions,
                        "messages", List.of(Map.of("role", "user", "content", input)),
                        "output_config", Map.of("format", Map.of("type", "json_schema", "schema", schema))))
                .retrieve()
                .body(JsonNode.class);
        if (response == null || !"end_turn".equals(response.path("stop_reason").asText())) {
            throw new LlmException("The model did not finish its answer");
        }
        for (JsonNode block : response.path("content")) {
            if ("text".equals(block.path("type").asText())) {
                return block.path("text").asText();
            }
        }
        throw new LlmException("The answer contains no text");
    }

    @Override
    public String model() {
        return model;
    }
}

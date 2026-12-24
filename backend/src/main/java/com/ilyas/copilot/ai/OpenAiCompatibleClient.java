package com.ilyas.copilot.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.ilyas.copilot.config.AiProperties;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/** Chat Completions format, served by OpenAI and by many other providers and local runtimes. */
public class OpenAiCompatibleClient implements LlmClient {

    private final RestClient http;
    private final String model;

    public OpenAiCompatibleClient(RestClient.Builder builder, AiProperties.Llm llm) {
        if (llm.model() == null || llm.model().isBlank() || llm.baseUrl() == null || llm.baseUrl().isBlank()) {
            throw new IllegalStateException("LLM_PROVIDER=openai requires LLM_MODEL and LLM_BASE_URL");
        }
        this.model = llm.model();
        this.http = builder.baseUrl(llm.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + llm.apiKey())
                .build();
    }

    @Override
    public String complete(String instructions, String input) {
        JsonNode response = http.post().uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "model", model,
                        "response_format", Map.of("type", "json_object"),
                        "messages", List.of(
                                Map.of("role", "system", "content", instructions),
                                Map.of("role", "user", "content", input))))
                .retrieve()
                .body(JsonNode.class);
        String text = response == null ? "" : response.path("choices").path(0).path("message").path("content").asText();
        if (text.isBlank()) {
            throw new LlmException("The answer contains no text");
        }
        return text;
    }

    @Override
    public String model() {
        return model;
    }
}

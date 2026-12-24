package com.ilyas.copilot.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ilyas.copilot.ai.AiAnalysisService;
import com.ilyas.copilot.ai.AnthropicClient;
import com.ilyas.copilot.ai.LlmAnalysisService;
import com.ilyas.copilot.ai.LlmClient;
import com.ilyas.copilot.ai.LocalAnalysisService;
import com.ilyas.copilot.ai.OpenAiCompatibleClient;
import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class AiConfig {

    @Bean
    AiAnalysisService aiAnalysisService(AiProperties properties, RestClient.Builder builder, ObjectMapper mapper) {
        return switch (properties.mode()) {
            case "local" -> new LocalAnalysisService();
            case "llm" -> new LlmAnalysisService(client(properties.llm(), builder, mapper), mapper);
            default -> throw new IllegalStateException("AI_MODE must be 'local' or 'llm'");
        };
    }

    private static LlmClient client(AiProperties.Llm llm, RestClient.Builder builder, ObjectMapper mapper) {
        if (llm.apiKey() == null || llm.apiKey().isBlank()) {
            throw new IllegalStateException("AI_MODE=llm requires LLM_API_KEY");
        }
        var requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(llm.timeout()).build());
        requests.setReadTimeout(llm.timeout());
        builder.requestFactory(requests);
        return switch (llm.provider()) {
            case "anthropic" -> new AnthropicClient(builder, llm, mapper);
            case "openai" -> new OpenAiCompatibleClient(builder, llm);
            default -> throw new IllegalStateException("LLM_PROVIDER must be 'anthropic' or 'openai'");
        };
    }
}

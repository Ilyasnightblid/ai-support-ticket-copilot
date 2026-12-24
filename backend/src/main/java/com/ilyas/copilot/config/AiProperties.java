package com.ilyas.copilot.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code mode} is "local" (default) or "llm". The key only ever comes from the environment. */
@ConfigurationProperties("app.ai")
public record AiProperties(String mode, Llm llm) {

    public record Llm(String provider, String apiKey, String model, String baseUrl, Duration timeout) {
    }
}

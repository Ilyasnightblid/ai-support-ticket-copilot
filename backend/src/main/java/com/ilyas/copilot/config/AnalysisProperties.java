package com.ilyas.copilot.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.analysis")
public record AnalysisProperties(Duration sweepDelay, Duration staleAfter) {
}

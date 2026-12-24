package com.ilyas.copilot.web;

import com.ilyas.copilot.dto.MetricsDto;
import com.ilyas.copilot.service.MetricsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/metrics")
public class MetricsController {

    private final MetricsService metrics;

    public MetricsController(MetricsService metrics) {
        this.metrics = metrics;
    }

    @GetMapping
    public MetricsDto metrics() {
        return metrics.metrics();
    }
}

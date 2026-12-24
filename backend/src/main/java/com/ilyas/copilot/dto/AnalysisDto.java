package com.ilyas.copilot.dto;

import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;
import com.ilyas.copilot.domain.Team;
import java.time.Instant;

public record AnalysisDto(
        Category category,
        Priority priority,
        String summary,
        Team suggestedTeam,
        String analyser,
        Instant analysedAt) {
}

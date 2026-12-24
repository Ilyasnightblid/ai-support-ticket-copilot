package com.ilyas.copilot.ai;

import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;
import com.ilyas.copilot.domain.Team;

public record AnalysisResult(
        Category category,
        Priority priority,
        String summary,
        String draftReply,
        String analyser) {

    public Team team() {
        return category.team();
    }
}

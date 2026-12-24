package com.ilyas.copilot.dto;

import com.ilyas.copilot.domain.AnalysisStatus;
import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;
import com.ilyas.copilot.domain.Team;
import com.ilyas.copilot.domain.TicketStatus;
import java.time.Instant;

/** Analysis and assignee fields are null for requesters. */
public record TicketSummaryDto(
        Long id,
        String title,
        TicketStatus status,
        AnalysisStatus analysisStatus,
        Category category,
        Priority priority,
        Team suggestedTeam,
        String requesterName,
        String assigneeName,
        Instant createdAt) {
}

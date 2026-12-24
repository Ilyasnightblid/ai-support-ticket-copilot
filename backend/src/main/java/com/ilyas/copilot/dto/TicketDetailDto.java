package com.ilyas.copilot.dto;

import com.ilyas.copilot.domain.AnalysisStatus;
import com.ilyas.copilot.domain.TicketStatus;
import java.time.Instant;

/** For requesters {@code analysis} is null and {@code reply} is present only once approved. */
public record TicketDetailDto(
        Long id,
        String title,
        String description,
        TicketStatus status,
        AnalysisStatus analysisStatus,
        String requesterName,
        String assigneeName,
        Long assigneeId,
        Instant createdAt,
        Instant updatedAt,
        AnalysisDto analysis,
        ReplyDto reply) {
}

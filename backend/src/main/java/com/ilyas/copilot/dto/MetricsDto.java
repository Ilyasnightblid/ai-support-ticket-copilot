package com.ilyas.copilot.dto;

import java.util.Map;

public record MetricsDto(
        long totalTickets,
        Map<String, Long> byStatus,
        Map<String, Long> byCategory,
        Map<String, Long> byPriority,
        Map<String, Long> byTeam,
        long failedAnalyses,
        long approvedReplies,
        long approvedWithoutEdit,
        Double averageMinutesToApproval) {
}

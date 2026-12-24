package com.ilyas.copilot.dto;

import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;
import com.ilyas.copilot.domain.TicketStatus;

public record TicketFilter(TicketStatus status, Category category, Priority priority, String q, boolean assignedToMe) {
}

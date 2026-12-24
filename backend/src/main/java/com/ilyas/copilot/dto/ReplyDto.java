package com.ilyas.copilot.dto;

import java.time.Instant;

public record ReplyDto(String content, boolean approved, String approvedBy, Instant approvedAt) {
}

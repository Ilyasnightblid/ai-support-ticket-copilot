package com.ilyas.copilot.dto;

import com.ilyas.copilot.domain.AuditAction;
import com.ilyas.copilot.domain.AuditEvent;
import java.time.Instant;

public record AuditEventDto(AuditAction action, String actor, String detail, Instant at) {

    public static AuditEventDto from(AuditEvent event) {
        return new AuditEventDto(event.getAction(), event.getActor(), event.getDetail(), event.getCreatedAt());
    }
}

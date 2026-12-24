package com.ilyas.copilot.service;

import com.ilyas.copilot.domain.AuditAction;
import com.ilyas.copilot.domain.AuditEvent;
import com.ilyas.copilot.dto.AuditEventDto;
import com.ilyas.copilot.repo.AuditEventRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    public static final String SYSTEM = "system";

    private final AuditEventRepository events;

    public AuditService(AuditEventRepository events) {
        this.events = events;
    }

    /** Joins the caller's transaction so an action and its trace are saved together or not at all. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Long ticketId, String actor, AuditAction action, String detail) {
        events.save(new AuditEvent(ticketId, actor, action, detail));
    }

    @Transactional(readOnly = true)
    public List<AuditEventDto> history(Long ticketId) {
        return events.findByTicketIdOrderById(ticketId).stream().map(AuditEventDto::from).toList();
    }
}

package com.ilyas.copilot.web;

import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;
import com.ilyas.copilot.domain.TicketStatus;
import com.ilyas.copilot.dto.AssignRequest;
import com.ilyas.copilot.dto.AuditEventDto;
import com.ilyas.copilot.dto.CreateTicketRequest;
import com.ilyas.copilot.dto.PageDto;
import com.ilyas.copilot.dto.ReplyRequest;
import com.ilyas.copilot.dto.TicketDetailDto;
import com.ilyas.copilot.dto.TicketFilter;
import com.ilyas.copilot.dto.TicketSummaryDto;
import com.ilyas.copilot.security.AuthUser;
import com.ilyas.copilot.service.AuditService;
import com.ilyas.copilot.service.TicketService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private static final String STAFF = "hasAnyRole('AGENT','ADMIN')";

    private final TicketService tickets;
    private final AuditService audit;

    public TicketController(TicketService tickets, AuditService audit) {
        this.tickets = tickets;
        this.audit = audit;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDetailDto create(@AuthenticationPrincipal AuthUser user,
            @Valid @RequestBody CreateTicketRequest request) {
        return tickets.create(user, request);
    }

    @GetMapping
    public PageDto<TicketSummaryDto> list(@AuthenticationPrincipal AuthUser user,
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) Category category,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "false") boolean assignedToMe,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return tickets.list(user, new TicketFilter(status, category, priority, q, assignedToMe), page, size);
    }

    @GetMapping("/{id}")
    public TicketDetailDto get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return tickets.get(user, id);
    }

    @GetMapping("/{id}/audit")
    @PreAuthorize(STAFF)
    public List<AuditEventDto> audit(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        tickets.get(user, id);
        return audit.history(id);
    }

    @PutMapping("/{id}/assignee")
    @PreAuthorize(STAFF)
    public TicketDetailDto assign(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
            @Valid @RequestBody AssignRequest request) {
        return tickets.assign(user, id, request.assigneeId());
    }

    @PostMapping("/{id}/start")
    @PreAuthorize(STAFF)
    public TicketDetailDto start(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return tickets.start(user, id);
    }

    @PutMapping("/{id}/draft")
    @PreAuthorize(STAFF)
    public TicketDetailDto saveDraft(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
            @Valid @RequestBody ReplyRequest request) {
        return tickets.saveDraft(user, id, request.content());
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize(STAFF)
    public TicketDetailDto approve(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
            @Valid @RequestBody ReplyRequest request) {
        return tickets.approve(user, id, request.content());
    }

    @PostMapping("/{id}/resolve")
    @PreAuthorize(STAFF)
    public TicketDetailDto resolve(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return tickets.resolve(user, id);
    }

    @PostMapping("/{id}/reanalyse")
    @PreAuthorize(STAFF)
    public TicketDetailDto reanalyse(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return tickets.reanalyse(user, id);
    }
}

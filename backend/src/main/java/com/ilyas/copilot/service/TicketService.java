package com.ilyas.copilot.service;

import com.ilyas.copilot.domain.AppUser;
import com.ilyas.copilot.domain.AuditAction;
import com.ilyas.copilot.domain.Reply;
import com.ilyas.copilot.domain.Ticket;
import com.ilyas.copilot.domain.TicketStatus;
import com.ilyas.copilot.dto.CreateTicketRequest;
import com.ilyas.copilot.dto.PageDto;
import com.ilyas.copilot.dto.TicketDetailDto;
import com.ilyas.copilot.dto.TicketFilter;
import com.ilyas.copilot.dto.TicketSummaryDto;
import com.ilyas.copilot.messaging.AnalysisRequestedEvent;
import com.ilyas.copilot.repo.AppUserRepository;
import com.ilyas.copilot.repo.ReplyRepository;
import com.ilyas.copilot.repo.TicketRepository;
import com.ilyas.copilot.security.AuthUser;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TicketService {

    private static final int MAX_PAGE_SIZE = 100;

    private final TicketRepository tickets;
    private final ReplyRepository replies;
    private final AppUserRepository users;
    private final AuditService audit;
    private final ApplicationEventPublisher events;

    public TicketService(TicketRepository tickets, ReplyRepository replies, AppUserRepository users,
            AuditService audit, ApplicationEventPublisher events) {
        this.tickets = tickets;
        this.replies = replies;
        this.users = users;
        this.audit = audit;
        this.events = events;
    }

    public TicketDetailDto create(AuthUser actor, CreateTicketRequest request) {
        Ticket ticket = tickets.save(new Ticket(request.title().strip(), request.description().strip(),
                user(actor.id())));
        audit.record(ticket.getId(), actor.email(), AuditAction.TICKET_CREATED, null);
        requestAnalysis(ticket);
        return TicketMapper.detail(ticket, null, actor);
    }

    @Transactional(readOnly = true)
    public PageDto<TicketSummaryDto> list(AuthUser actor, TicketFilter filter, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        Page<Ticket> result = tickets.findAll(TicketSpecifications.visibleTo(actor, filter), pageable);
        return new PageDto<>(result.map(t -> TicketMapper.summary(t, actor)).getContent(),
                result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public TicketDetailDto get(AuthUser actor, Long id) {
        return detail(find(actor, id), actor);
    }

    public TicketDetailDto assign(AuthUser actor, Long id, Long assigneeId) {
        Ticket ticket = find(actor, id);
        AppUser assignee = user(assigneeId);
        if (!assignee.isStaff() || !assignee.isEnabled()) {
            throw new ConflictException("Tickets can only be assigned to an active agent or admin");
        }
        ticket.assignTo(assignee);
        audit.record(id, actor.email(), AuditAction.ASSIGNED, assignee.getEmail());
        return detail(ticket, actor);
    }

    public TicketDetailDto start(AuthUser actor, Long id) {
        Ticket ticket = find(actor, id);
        ticket.startWork(user(actor.id()));
        audit.record(id, actor.email(), AuditAction.WORK_STARTED, null);
        return detail(ticket, actor);
    }

    public TicketDetailDto saveDraft(AuthUser actor, Long id, String content) {
        Ticket ticket = find(actor, id);
        ticket.requireReplyable();
        Reply reply = replyFor(ticket);
        reply.edit(content);
        replies.save(reply);
        audit.record(id, actor.email(), AuditAction.DRAFT_EDITED, null);
        return detail(ticket, actor);
    }

    /** Human approval: the only way a reply becomes visible to the requester. */
    public TicketDetailDto approve(AuthUser actor, Long id, String content) {
        Ticket ticket = find(actor, id);
        ticket.requireReplyable();
        AppUser approver = user(actor.id());
        Reply reply = replyFor(ticket);
        reply.approve(content, approver);
        replies.save(reply);
        if (ticket.getAssignee() == null) {
            ticket.assignTo(approver);
        }
        if (ticket.getStatus() != TicketStatus.IN_PROGRESS) {
            ticket.startWork(approver);
        }
        // The approved text itself is part of the trail.
        audit.record(id, actor.email(), AuditAction.REPLY_APPROVED, content);
        return detail(ticket, actor);
    }

    public TicketDetailDto resolve(AuthUser actor, Long id) {
        Ticket ticket = find(actor, id);
        ticket.resolve();
        audit.record(id, actor.email(), AuditAction.TICKET_RESOLVED, null);
        return detail(ticket, actor);
    }

    public TicketDetailDto reanalyse(AuthUser actor, Long id) {
        Ticket ticket = find(actor, id);
        if (replies.findByTicketId(id).map(Reply::isApproved).orElse(false)) {
            throw new ConflictException("A ticket with an approved reply cannot be analysed again");
        }
        ticket.requestReanalysis();
        audit.record(id, actor.email(), AuditAction.REANALYSIS_REQUESTED, null);
        requestAnalysis(ticket);
        return detail(ticket, actor);
    }

    private void requestAnalysis(Ticket ticket) {
        // Delivered to the broker only after this transaction commits.
        events.publishEvent(new AnalysisRequestedEvent(ticket.getId(), ticket.getAnalysisRequestId()));
    }

    /** Someone else's ticket is reported as missing, so requesters cannot probe which ids exist. */
    private Ticket find(AuthUser actor, Long id) {
        return tickets.findById(id)
                .filter(t -> actor.isStaff() || t.getRequester().getId().equals(actor.id()))
                .orElseThrow(() -> new NotFoundException("Ticket not found"));
    }

    private AppUser user(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
    }

    private Reply replyFor(Ticket ticket) {
        return replies.findByTicketId(ticket.getId()).orElseGet(() -> new Reply(ticket));
    }

    private TicketDetailDto detail(Ticket ticket, AuthUser viewer) {
        return TicketMapper.detail(ticket, replies.findByTicketId(ticket.getId()).orElse(null), viewer);
    }
}

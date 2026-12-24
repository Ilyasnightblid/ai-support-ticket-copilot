package com.ilyas.copilot.messaging;

import com.ilyas.copilot.ai.AiAnalysisService;
import com.ilyas.copilot.ai.AnalysisResult;
import com.ilyas.copilot.ai.TicketText;
import com.ilyas.copilot.domain.AuditAction;
import com.ilyas.copilot.domain.Reply;
import com.ilyas.copilot.domain.Ticket;
import com.ilyas.copilot.domain.TicketAnalysis;
import com.ilyas.copilot.repo.ReplyRepository;
import com.ilyas.copilot.repo.TicketAnalysisRepository;
import com.ilyas.copilot.repo.TicketRepository;
import com.ilyas.copilot.service.AuditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs one analysis in three steps: claim (transaction), analyse (no transaction, may be slow),
 * store (transaction). Safe to call any number of times with the same event.
 */
@Service
public class AnalysisProcessor {

    private final TicketRepository tickets;
    private final TicketAnalysisRepository analyses;
    private final ReplyRepository replies;
    private final AiAnalysisService ai;
    private final AuditService audit;
    private final TransactionTemplate transaction;

    public AnalysisProcessor(TicketRepository tickets, TicketAnalysisRepository analyses, ReplyRepository replies,
            AiAnalysisService ai, AuditService audit, TransactionTemplate transaction) {
        this.tickets = tickets;
        this.analyses = analyses;
        this.replies = replies;
        this.ai = ai;
        this.audit = audit;
        this.transaction = transaction;
    }

    public void process(AnalysisRequestedEvent event) {
        TicketText text = transaction.execute(status -> claim(event));
        if (text == null) {
            return;
        }
        AnalysisResult result = ai.analyse(text);
        transaction.executeWithoutResult(status -> store(event, result));
    }

    /** Called once all retries are exhausted. */
    public void markFailed(AnalysisRequestedEvent event, String reason) {
        transaction.executeWithoutResult(status -> tickets.findById(event.ticketId())
                .filter(ticket -> ticket.failAnalysis(event.requestId()))
                .ifPresent(ticket -> audit.record(ticket.getId(), AuditService.SYSTEM,
                        AuditAction.ANALYSIS_FAILED, reason)));
    }

    private TicketText claim(AnalysisRequestedEvent event) {
        return tickets.findById(event.ticketId())
                .filter(ticket -> ticket.claimForAnalysis(event.requestId()))
                .map(ticket -> new TicketText(ticket.getTitle(), ticket.getDescription(),
                        ticket.getRequester().getFullName()))
                .orElse(null);
    }

    private void store(AnalysisRequestedEvent event, AnalysisResult result) {
        Ticket ticket = tickets.findById(event.ticketId()).orElseThrow();
        if (!ticket.completeAnalysis(event.requestId())) {
            return;
        }
        TicketAnalysis analysis = analyses.findByTicketId(ticket.getId())
                .orElseGet(() -> new TicketAnalysis(ticket));
        analysis.update(result.category(), result.priority(), result.summary(), result.team(), result.analyser());
        analyses.save(analysis);
        Reply reply = replies.findByTicketId(ticket.getId()).orElseGet(() -> new Reply(ticket));
        reply.proposeDraft(result.draftReply());
        replies.save(reply);
        audit.record(ticket.getId(), AuditService.SYSTEM, AuditAction.ANALYSIS_COMPLETED,
                result.analyser() + ": " + result.category() + " / " + result.priority());
    }
}

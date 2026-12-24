package com.ilyas.copilot.domain;

import static com.ilyas.copilot.support.Fixtures.ticket;
import static com.ilyas.copilot.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class TicketTest {

    private final AppUser agent = user(2, Role.AGENT);
    private final Ticket ticket = ticket(1, user(1, Role.REQUESTER));
    private final UUID request = ticket.getAnalysisRequestId();

    @Test
    void followsTheLifecycle() {
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.NEW);
        assertThat(ticket.claimForAnalysis(request)).isTrue();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ANALYSING);
        assertThat(ticket.completeAnalysis(request)).isTrue();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ANALYSED);
        ticket.startWork(agent);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getAssignee()).isSameAs(agent);
        ticket.resolve();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.RESOLVED);
    }

    @Test
    void ignoresARedeliveryOnceAnalysed() {
        ticket.claimForAnalysis(request);
        ticket.completeAnalysis(request);

        assertThat(ticket.claimForAnalysis(request)).isFalse();
        assertThat(ticket.completeAnalysis(request)).isFalse();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ANALYSED);
    }

    @Test
    void canClaimAgainAfterACrashMidAnalysis() {
        ticket.claimForAnalysis(request);

        assertThat(ticket.claimForAnalysis(request)).isTrue();
    }

    @Test
    void ignoresASupersededRequest() {
        ticket.claimForAnalysis(request);
        ticket.completeAnalysis(request);
        ticket.requestReanalysis();

        assertThat(ticket.getAnalysisRequestId()).isNotEqualTo(request);
        assertThat(ticket.claimForAnalysis(request)).isFalse();
        assertThat(ticket.failAnalysis(request)).isFalse();
    }

    @Test
    void letsAnAgentTakeOverAFailedAnalysis() {
        ticket.claimForAnalysis(request);
        assertThat(ticket.failAnalysis(request)).isTrue();
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.NEW);
        assertThat(ticket.getAnalysisStatus()).isEqualTo(AnalysisStatus.FAILED);

        ticket.startWork(agent);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
    }

    @Test
    void refusesShortcuts() {
        assertThatThrownBy(() -> ticket.startWork(agent)).isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(ticket::resolve).isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(ticket::requireReplyable).isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(ticket::requestReanalysis).isInstanceOf(InvalidTransitionException.class);
    }

    @Test
    void anApprovedReplyIsFrozen() {
        Reply reply = new Reply(ticket);
        reply.proposeDraft("Draft");
        assertThat(reply.isEditedByHuman()).isFalse();
        reply.approve("Final", agent);

        assertThat(reply.isEditedByHuman()).isTrue();
        assertThat(reply.getApprovedBy()).isSameAs(agent);
        assertThatThrownBy(() -> reply.edit("Other")).isInstanceOf(InvalidTransitionException.class);
        assertThatThrownBy(() -> reply.proposeDraft("Other")).isInstanceOf(InvalidTransitionException.class);
    }
}

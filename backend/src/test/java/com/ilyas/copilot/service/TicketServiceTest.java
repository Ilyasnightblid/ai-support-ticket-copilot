package com.ilyas.copilot.service;

import static com.ilyas.copilot.support.Fixtures.principal;
import static com.ilyas.copilot.support.Fixtures.ticket;
import static com.ilyas.copilot.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ilyas.copilot.domain.AppUser;
import com.ilyas.copilot.domain.AuditAction;
import com.ilyas.copilot.domain.Reply;
import com.ilyas.copilot.domain.Role;
import com.ilyas.copilot.domain.Ticket;
import com.ilyas.copilot.domain.TicketStatus;
import com.ilyas.copilot.dto.CreateTicketRequest;
import com.ilyas.copilot.dto.TicketDetailDto;
import com.ilyas.copilot.messaging.AnalysisRequestedEvent;
import com.ilyas.copilot.repo.AppUserRepository;
import com.ilyas.copilot.repo.ReplyRepository;
import com.ilyas.copilot.repo.TicketRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository tickets;
    @Mock
    private ReplyRepository replies;
    @Mock
    private AppUserRepository users;
    @Mock
    private AuditService audit;
    @Mock
    private ApplicationEventPublisher events;
    @InjectMocks
    private TicketService service;

    private final AppUser owner = user(1, Role.REQUESTER);
    private final AppUser stranger = user(2, Role.REQUESTER);
    private final AppUser agent = user(3, Role.AGENT);

    @Test
    void creationRequestsAnAnalysisWithoutRunningIt() {
        when(users.findById(1L)).thenReturn(Optional.of(owner));
        when(tickets.save(any())).thenAnswer(call -> call.getArgument(0));

        TicketDetailDto created = service.create(principal(owner),
                new CreateTicketRequest("  VPN down  ", "It does not connect"));

        assertThat(created.title()).isEqualTo("VPN down");
        assertThat(created.status()).isEqualTo(TicketStatus.NEW);
        assertThat(created.analysis()).isNull();
        verify(events).publishEvent(any(AnalysisRequestedEvent.class));
    }

    @Test
    void hidesSomeoneElsesTicketAsMissing() {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket(10, owner)));

        assertThatThrownBy(() -> service.get(principal(stranger), 10L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void hidesAnUnapprovedDraftFromItsRequester() {
        Ticket ticket = analysed(owner);
        Reply reply = new Reply(ticket);
        reply.proposeDraft("secret draft");
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket));
        when(replies.findByTicketId(10L)).thenReturn(Optional.of(reply));

        assertThat(service.get(principal(owner), 10L).reply()).isNull();
        assertThat(service.get(principal(agent), 10L).reply().content()).isEqualTo("secret draft");
    }

    @Test
    void approvalRecordsTheApproverAndTheExactText() {
        Ticket ticket = analysed(owner);
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket));
        when(users.findById(3L)).thenReturn(Optional.of(agent));
        when(replies.findByTicketId(10L)).thenReturn(Optional.of(new Reply(ticket)));

        service.approve(principal(agent), 10L, "Final answer");

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
        assertThat(ticket.getAssignee()).isSameAs(agent);
        verify(audit).record(10L, agent.getEmail(), AuditAction.REPLY_APPROVED, "Final answer");
    }

    @Test
    void refusesToAssignATicketToARequester() {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket(10, owner)));
        when(users.findById(2L)).thenReturn(Optional.of(stranger));

        assertThatThrownBy(() -> service.assign(principal(agent), 10L, 2L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void refusesToReanalyseAfterAnApproval() {
        Ticket ticket = analysed(owner);
        Reply reply = new Reply(ticket);
        reply.approve("Sent", agent);
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket));
        when(replies.findByTicketId(10L)).thenReturn(Optional.of(reply));

        assertThatThrownBy(() -> service.reanalyse(principal(agent), 10L)).isInstanceOf(ConflictException.class);
        verify(events, never()).publishEvent(any(AnalysisRequestedEvent.class));
    }

    private Ticket analysed(AppUser requester) {
        Ticket ticket = ticket(10, requester);
        ticket.claimForAnalysis(ticket.getAnalysisRequestId());
        ticket.completeAnalysis(ticket.getAnalysisRequestId());
        return ticket;
    }
}

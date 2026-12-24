package com.ilyas.copilot.messaging;

import static com.ilyas.copilot.support.Fixtures.ticket;
import static com.ilyas.copilot.support.Fixtures.user;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ilyas.copilot.ai.AiAnalysisService;
import com.ilyas.copilot.ai.AnalysisResult;
import com.ilyas.copilot.ai.LlmException;
import com.ilyas.copilot.domain.AnalysisStatus;
import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;
import com.ilyas.copilot.domain.Role;
import com.ilyas.copilot.domain.Ticket;
import com.ilyas.copilot.domain.TicketStatus;
import com.ilyas.copilot.repo.ReplyRepository;
import com.ilyas.copilot.repo.TicketAnalysisRepository;
import com.ilyas.copilot.repo.TicketRepository;
import com.ilyas.copilot.service.AuditService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class AnalysisProcessorTest {

    private final TicketRepository tickets = mock(TicketRepository.class);
    private final TicketAnalysisRepository analyses = mock(TicketAnalysisRepository.class);
    private final AiAnalysisService ai = mock(AiAnalysisService.class);
    private final AnalysisProcessor processor = new AnalysisProcessor(tickets, analyses,
            mock(ReplyRepository.class), ai, mock(AuditService.class),
            new TransactionTemplate(mock(PlatformTransactionManager.class)));

    private final Ticket ticket = ticket(1, user(1, Role.REQUESTER));
    private final AnalysisRequestedEvent event = new AnalysisRequestedEvent(1L, ticket.getAnalysisRequestId());

    @BeforeEach
    void findTheTicket() {
        when(tickets.findById(1L)).thenReturn(Optional.of(ticket));
    }

    @Test
    void analysesOnceEvenWhenDeliveredTwice() {
        when(ai.analyse(any())).thenReturn(
                new AnalysisResult(Category.NETWORK, Priority.MEDIUM, "s", "d", "test"));

        processor.process(event);
        processor.process(event);

        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.ANALYSED);
        verify(ai, times(1)).analyse(any());
        verify(analyses, times(1)).save(any());
    }

    @Test
    void leavesTheTicketRetryableWhenTheAnalyserFails() {
        when(ai.analyse(any())).thenThrow(new LlmException("boom"));

        assertThatThrownBy(() -> processor.process(event)).isInstanceOf(LlmException.class);

        assertThat(ticket.getAnalysisStatus()).isEqualTo(AnalysisStatus.RUNNING);
        verify(analyses, never()).save(any());
    }

    @Test
    void flagsTheTicketAfterTheLastRetry() {
        processor.markFailed(event, "LlmException");

        assertThat(ticket.getAnalysisStatus()).isEqualTo(AnalysisStatus.FAILED);
        assertThat(ticket.getStatus()).isEqualTo(TicketStatus.NEW);
    }
}

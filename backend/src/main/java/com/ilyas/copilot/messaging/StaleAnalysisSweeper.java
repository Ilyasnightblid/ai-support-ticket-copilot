package com.ilyas.copilot.messaging;

import com.ilyas.copilot.config.AnalysisProperties;
import com.ilyas.copilot.domain.AnalysisStatus;
import com.ilyas.copilot.repo.TicketRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Republishes analyses that never finished, for example because the broker was down at publish time. */
@Component
public class StaleAnalysisSweeper {

    private final TicketRepository tickets;
    private final ApplicationEventPublisher events;
    private final AnalysisProperties properties;

    public StaleAnalysisSweeper(TicketRepository tickets, ApplicationEventPublisher events,
            AnalysisProperties properties) {
        this.tickets = tickets;
        this.events = events;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${app.analysis.sweep-delay}", initialDelayString = "${app.analysis.sweep-delay}")
    @Transactional
    public void republishStale() {
        Instant limit = Instant.now().minus(properties.staleAfter());
        tickets.findByAnalysisStatusInAndAnalysisRequestedAtBefore(
                        List.of(AnalysisStatus.PENDING, AnalysisStatus.RUNNING), limit)
                .forEach(ticket -> {
                    ticket.markRepublished();
                    events.publishEvent(new AnalysisRequestedEvent(ticket.getId(), ticket.getAnalysisRequestId()));
                });
    }
}

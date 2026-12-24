package com.ilyas.copilot.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class TicketEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(TicketEventPublisher.class);

    private final RabbitTemplate rabbit;

    public TicketEventPublisher(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    /** After commit, so that a consumer never looks for a ticket that is not there yet. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(AnalysisRequestedEvent event) {
        try {
            rabbit.convertAndSend(AnalysisQueues.EXCHANGE, AnalysisQueues.ROUTING_KEY, event);
        } catch (AmqpException e) {
            // The ticket is saved; StaleAnalysisSweeper will publish it again.
            log.warn("Could not publish analysis request for ticket {}: {}", event.ticketId(), e.getMessage());
        }
    }
}

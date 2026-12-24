package com.ilyas.copilot.messaging;

import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.ObjectMapper;

/** After the last retry: flag the ticket, then reject the message so it lands in the DLQ. */
@Component
public class DeadLetteringRecoverer extends RejectAndDontRequeueRecoverer {

    private static final Logger log = LoggerFactory.getLogger(DeadLetteringRecoverer.class);

    private final AnalysisProcessor processor;
    private final ObjectMapper objectMapper;

    public DeadLetteringRecoverer(AnalysisProcessor processor, ObjectMapper objectMapper) {
        this.processor = processor;
        this.objectMapper = objectMapper;
    }

    @Override
    public void recover(Message message, Throwable cause) {
        Throwable root = cause;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        try {
            AnalysisRequestedEvent event = objectMapper.readValue(message.getBody(), AnalysisRequestedEvent.class);
            log.error("Analysis of ticket {} failed permanently", event.ticketId(), cause);
            // Only the exception type is stored: messages could quote provider responses.
            processor.markFailed(event, root.getClass().getSimpleName());
        } catch (IOException e) {
            log.error("Unreadable analysis message", e);
        }
        super.recover(message, cause);
    }
}

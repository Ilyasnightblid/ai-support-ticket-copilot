package com.ilyas.copilot.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class AnalysisConsumer {

    private final AnalysisProcessor processor;

    public AnalysisConsumer(AnalysisProcessor processor) {
        this.processor = processor;
    }

    @RabbitListener(queues = AnalysisQueues.QUEUE)
    public void onAnalysisRequested(AnalysisRequestedEvent event) {
        processor.process(event);
    }
}

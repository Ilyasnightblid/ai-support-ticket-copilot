package com.ilyas.copilot.config;

import com.ilyas.copilot.messaging.AnalysisQueues;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    DirectExchange ticketExchange() {
        return new DirectExchange(AnalysisQueues.EXCHANGE);
    }

    @Bean
    DirectExchange deadLetterExchange() {
        return new DirectExchange(AnalysisQueues.DEAD_LETTER_EXCHANGE);
    }

    @Bean
    Queue analysisQueue() {
        return QueueBuilder.durable(AnalysisQueues.QUEUE)
                .deadLetterExchange(AnalysisQueues.DEAD_LETTER_EXCHANGE)
                .deadLetterRoutingKey(AnalysisQueues.ROUTING_KEY)
                .build();
    }

    @Bean
    Queue deadLetterQueue() {
        return QueueBuilder.durable(AnalysisQueues.DEAD_LETTER_QUEUE).build();
    }

    @Bean
    Binding analysisBinding() {
        return BindingBuilder.bind(analysisQueue()).to(ticketExchange()).with(AnalysisQueues.ROUTING_KEY);
    }

    @Bean
    Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue()).to(deadLetterExchange()).with(AnalysisQueues.ROUTING_KEY);
    }
}

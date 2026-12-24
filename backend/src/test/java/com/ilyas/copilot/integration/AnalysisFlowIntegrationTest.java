package com.ilyas.copilot.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.fasterxml.jackson.databind.JsonNode;
import com.ilyas.copilot.ai.LlmException;
import com.ilyas.copilot.ai.TicketText;
import com.ilyas.copilot.domain.Role;
import com.ilyas.copilot.domain.Ticket;
import com.ilyas.copilot.messaging.AnalysisQueues;
import com.ilyas.copilot.messaging.AnalysisRequestedEvent;
import com.ilyas.copilot.repo.TicketRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;

/** Ticket created, event consumed through RabbitMQ, analysis stored: including the failure paths. */
class AnalysisFlowIntegrationTest extends IntegrationTest {

    @Autowired
    private RabbitTemplate rabbit;
    @Autowired
    private TicketRepository tickets;

    private Session agent;

    @BeforeEach
    void signInAndEmptyTheDeadLetterQueue() throws Exception {
        agent = signIn(Role.AGENT);
        while (rabbit.receive(AnalysisQueues.DEAD_LETTER_QUEUE) != null) {
            // discard messages left by an earlier test
        }
    }

    @Test
    void analysesANewTicketInTheBackground() throws Exception {
        long id = createTicket(agent, "VPN keeps dropping", "The VPN disconnects every few minutes.");

        eventually(() -> assertThat(view(id).get("status").asText()).isEqualTo("ANALYSED"));

        JsonNode ticket = view(id);
        assertThat(ticket.get("analysis").get("category").asText()).isEqualTo("NETWORK");
        assertThat(ticket.get("analysis").get("suggestedTeam").asText()).isEqualTo("INFRASTRUCTURE");
        assertThat(ticket.get("reply").get("approved").asBoolean()).isFalse();
    }

    @Test
    void retriesATransientFailure() throws Exception {
        doThrow(new LlmException("first")).doThrow(new LlmException("second")).doCallRealMethod()
                .when(ai).analyse(argThat(this::isRetryTicket));

        long id = createTicket(agent, "Retry me please", "The laptop screen flickers.");

        eventually(() -> assertThat(view(id).get("status").asText()).isEqualTo("ANALYSED"));
        verify(ai, times(3)).analyse(argThat(this::isRetryTicket));
    }

    @Test
    void deadLettersAfterThreeAttemptsAndCanBeRetriedByAnAgent() throws Exception {
        doThrow(new LlmException("down")).when(ai).analyse(argThat(this::isDoomedTicket));

        long id = createTicket(agent, "Doomed ticket", "The printer is jammed again.");

        eventually(() -> assertThat(view(id).get("analysisStatus").asText()).isEqualTo("FAILED"));
        assertThat(view(id).get("status").asText()).isEqualTo("NEW");
        verify(ai, times(3)).analyse(argThat(this::isDoomedTicket));
        eventually(() -> assertThat(rabbit.receive(AnalysisQueues.DEAD_LETTER_QUEUE)).isNotNull());

        doCallRealMethod().when(ai).analyse(argThat(this::isDoomedTicket));
        json(as(agent, post("/api/tickets/" + id + "/reanalyse")), 200);

        eventually(() -> assertThat(view(id).get("status").asText()).isEqualTo("ANALYSED"));
    }

    @Test
    void ignoresDuplicateAndStaleMessages() throws Exception {
        long id = createTicket(agent, "Duplicate delivery", "I cannot log in to my account.");
        eventually(() -> assertThat(view(id).get("status").asText()).isEqualTo("ANALYSED"));
        Ticket stored = tickets.findById(id).orElseThrow();

        publish(new AnalysisRequestedEvent(id, stored.getAnalysisRequestId()));
        publish(new AnalysisRequestedEvent(id, UUID.randomUUID()));
        publish(new AnalysisRequestedEvent(-1L, UUID.randomUUID()));
        // A later ticket being analysed proves the three messages above have been consumed.
        long later = createTicket(agent, "After the duplicates", "Refund my invoice please.");
        eventually(() -> assertThat(view(later).get("status").asText()).isEqualTo("ANALYSED"));

        verify(ai, times(1)).analyse(argThat(t -> t != null && t.title().equals("Duplicate delivery")));
        long completions = 0;
        for (JsonNode event : json(as(agent, get("/api/tickets/" + id + "/audit")), 200)) {
            completions += event.get("action").asText().equals("ANALYSIS_COMPLETED") ? 1 : 0;
        }
        assertThat(completions).isOne();
    }

    private void publish(AnalysisRequestedEvent event) {
        rabbit.convertAndSend(AnalysisQueues.EXCHANGE, AnalysisQueues.ROUTING_KEY, event);
    }

    private boolean isRetryTicket(TicketText text) {
        return text != null && text.title().equals("Retry me please");
    }

    private boolean isDoomedTicket(TicketText text) {
        return text != null && text.title().equals("Doomed ticket");
    }

    private JsonNode view(long id) throws Exception {
        return json(as(agent, get("/api/tickets/" + id)), 200);
    }
}

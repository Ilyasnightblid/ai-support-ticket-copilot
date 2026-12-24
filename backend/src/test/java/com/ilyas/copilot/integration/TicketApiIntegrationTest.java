package com.ilyas.copilot.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import com.fasterxml.jackson.databind.JsonNode;
import com.ilyas.copilot.domain.Role;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TicketApiIntegrationTest extends IntegrationTest {

    private Session requester;
    private Session other;
    private Session agent;
    private Session admin;
    private long ticket;

    @BeforeEach
    void createAnAnalysedTicket() throws Exception {
        requester = signIn(Role.REQUESTER);
        other = signIn(Role.REQUESTER);
        agent = signIn(Role.AGENT);
        admin = signIn(Role.ADMIN);
        ticket = createTicket(requester, "Invoice charged twice", "Please refund the second payment.");
        eventually(() -> assertThat(view(agent).get("status").asText()).isEqualTo("ANALYSED"));
    }

    @Test
    void rejectsAnonymousAndForgedRequests() throws Exception {
        json(get("/api/tickets"), 401);
        json(get("/api/tickets").header("Authorization", "Bearer forged"), 401);
        json(body(post("/api/auth/login"), Map.of("email", "nobody@test.local", "password", "x")), 401);
    }

    @Test
    void requesterSeesOnlyOwnTicketsAndNothingInternal() throws Exception {
        JsonNode own = view(requester);
        assertThat(own.get("analysis").isNull()).isTrue();
        assertThat(own.get("reply").isNull()).isTrue();

        json(as(other, get("/api/tickets/" + ticket)), 404);
        assertThat(json(as(other, get("/api/tickets")), 200).get("total").asLong()).isZero();

        // Filtering on an analysis field must not reveal the analysis.
        JsonNode filtered = json(as(requester, get("/api/tickets?category=NETWORK&priority=CRITICAL")), 200);
        assertThat(filtered.get("total").asLong()).isEqualTo(1);
        assertThat(filtered.get("items").get(0).get("category").isNull()).isTrue();
    }

    @Test
    void requesterCannotUseAgentOrAdminEndpoints() throws Exception {
        Object reply = Map.of("content", "x");
        json(as(requester, get("/api/tickets/" + ticket + "/audit")), 403);
        json(as(requester, body(put("/api/tickets/" + ticket + "/draft"), reply)), 403);
        json(as(requester, body(post("/api/tickets/" + ticket + "/approve"), reply)), 403);
        json(as(requester, body(put("/api/tickets/" + ticket + "/assignee"),
                Map.of("assigneeId", agent.user().getId()))), 403);
        for (String action : new String[] {"start", "resolve", "reanalyse"}) {
            json(as(requester, post("/api/tickets/" + ticket + "/" + action)), 403);
        }
        json(as(requester, get("/api/users")), 403);
        json(as(requester, get("/api/users/staff")), 403);
        json(as(requester, get("/api/metrics")), 403);
    }

    @Test
    void userManagementAndMetricsAreForAdminsOnly() throws Exception {
        json(as(agent, get("/api/users")), 403);
        json(as(agent, get("/api/metrics")), 403);
        json(as(agent, get("/api/users/staff")), 200);
        json(as(admin, get("/api/users")), 200);
        assertThat(json(as(admin, get("/api/metrics")), 200).get("totalTickets").asLong()).isPositive();
    }

    @Test
    void agentApprovesADraftAndTheTrailShowsWhoAndWhen() throws Exception {
        String base = "/api/tickets/" + ticket;
        assertThat(view(agent).get("analysis").get("category").asText()).isEqualTo("BILLING");

        json(as(agent, body(put(base + "/draft"), Map.of("content", "Working version"))), 200);
        json(as(agent, body(post(base + "/approve"), Map.of("content", "We refunded you."))), 200);

        JsonNode seenByRequester = view(requester).get("reply");
        assertThat(seenByRequester.get("content").asText()).isEqualTo("We refunded you.");
        assertThat(seenByRequester.get("approved").asBoolean()).isTrue();

        json(as(agent, body(put(base + "/draft"), Map.of("content", "Too late"))), 409);
        json(as(agent, post(base + "/reanalyse")), 409);
        assertThat(json(as(agent, post(base + "/resolve")), 200).get("status").asText()).isEqualTo("RESOLVED");

        JsonNode trail = json(as(admin, get(base + "/audit")), 200);
        JsonNode approval = null;
        for (JsonNode event : trail) {
            if (event.get("action").asText().equals("REPLY_APPROVED")) {
                approval = event;
            }
        }
        assertThat(approval).isNotNull();
        assertThat(approval.get("actor").asText()).isEqualTo(agent.user().getEmail());
        assertThat(approval.get("at").asText()).isNotBlank();
        assertThat(approval.get("detail").asText()).isEqualTo("We refunded you.");
    }

    @Test
    void filtersTheStaffList() throws Exception {
        String query = "/api/tickets?q=charged twice&category=BILLING&status=ANALYSED&size=100";
        assertThat(json(as(agent, get(query)), 200).get("total").asLong()).isPositive();
        assertThat(json(as(agent, get("/api/tickets?q=100%_nothing")), 200).get("total").asLong()).isZero();
        assertThat(json(as(agent, get("/api/tickets?assignedToMe=true")), 200).get("total").asLong()).isZero();

        json(as(agent, body(put("/api/tickets/" + ticket + "/assignee"),
                Map.of("assigneeId", agent.user().getId()))), 200);

        assertThat(json(as(agent, get("/api/tickets?assignedToMe=true")), 200).get("total").asLong()).isOne();
    }

    @Test
    void adminCanCreateAndDisableAUserWhoseTokenThenStopsWorking() throws Exception {
        long id = other.user().getId();
        json(as(other, get("/api/auth/me")), 200);

        json(as(admin, body(put("/api/users/" + id + "/enabled"), Map.of("enabled", false))), 200);

        json(as(other, get("/api/auth/me")), 401);
        Object newUser = Map.of("email", "created" + id + "@test.local", "fullName", "New Agent",
                "password", "long-enough", "role", "AGENT");
        json(as(admin, body(post("/api/users"), newUser)), 201);
        json(as(admin, body(post("/api/users"), newUser)), 409);
    }

    @Test
    void validatesInput() throws Exception {
        JsonNode problem = json(as(requester, body(post("/api/tickets"),
                Map.of("title", "x", "description", ""))), 400);

        assertThat(problem.get("errors").has("title")).isTrue();
        assertThat(problem.get("errors").has("description")).isTrue();
        json(as(agent, get("/api/tickets/999999999")), 404);
        json(as(agent, get("/api/tickets?status=NOPE")), 400);
    }

    @Test
    void publishesTheApiDescription() throws Exception {
        assertThat(json(get("/v3/api-docs"), 200).get("paths").has("/api/tickets")).isTrue();
    }

    private JsonNode view(Session session) throws Exception {
        return json(as(session, get("/api/tickets/" + ticket)), 200);
    }
}

package com.ilyas.copilot.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ilyas.copilot.ai.AiAnalysisService;
import com.ilyas.copilot.domain.AppUser;
import com.ilyas.copilot.domain.Role;
import com.ilyas.copilot.repo.AppUserRepository;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.awaitility.Awaitility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;

/**
 * The whole application against a real PostgreSQL and RabbitMQ (Docker required). Every integration
 * test shares this one context, so only one consumer ever listens on the queue.
 */
@SpringBootTest(properties = {
        "app.analysis.sweep-delay=1h",
        "spring.rabbitmq.listener.simple.retry.initial-interval=100ms"
})
@AutoConfigureMockMvc
abstract class IntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    @ServiceConnection
    static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:3.13-management-alpine");

    static {
        POSTGRES.start();
        RABBIT.start();
    }

    private static final String PASSWORD = "integration-pass";

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper mapper;
    @Autowired
    private AppUserRepository users;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoSpyBean
    protected AiAnalysisService ai;

    /** A freshly created account and its bearer token. */
    protected record Session(AppUser user, String token) {
    }

    protected Session signIn(Role role) throws Exception {
        String email = UUID.randomUUID() + "@test.local";
        AppUser user = users.save(new AppUser(email, passwordEncoder.encode(PASSWORD), "Test " + role, role));
        JsonNode body = json(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(Map.of("email", email, "password", PASSWORD))), 200);
        return new Session(user, body.get("token").asText());
    }

    protected MockHttpServletRequestBuilder as(Session session, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + session.token());
    }

    protected MockHttpServletRequestBuilder body(MockHttpServletRequestBuilder request, Object value)
            throws Exception {
        return request.contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(value));
    }

    protected JsonNode json(MockHttpServletRequestBuilder request, int expectedStatus) throws Exception {
        String content = mvc.perform(request).andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
        return content.isEmpty() ? mapper.nullNode() : mapper.readTree(content);
    }

    protected long createTicket(Session session, String title, String description) throws Exception {
        return json(as(session, body(post("/api/tickets"),
                Map.of("title", title, "description", description))), 201).get("id").asLong();
    }

    protected static void eventually(org.awaitility.core.ThrowingRunnable assertion) {
        Awaitility.await().atMost(Duration.ofSeconds(20)).untilAsserted(assertion);
    }
}

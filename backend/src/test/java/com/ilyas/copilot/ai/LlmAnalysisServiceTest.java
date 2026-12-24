package com.ilyas.copilot.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ilyas.copilot.config.AiProperties;
import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;
import com.ilyas.copilot.domain.Team;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** No network and no real key: the provider is simulated at the HTTP level. */
class LlmAnalysisServiceTest {

    private static final String ANSWER = """
            {"category":"NETWORK","priority":"HIGH","summary":"VPN is down.","draftReply":"Hello."}""";
    private static final TicketText TICKET = new TicketText("VPN", "VPN is down", "Lea Martin");

    private final ObjectMapper mapper = new ObjectMapper();
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

    @Test
    void readsAnAnthropicAnswerAndDerivesTheTeam() throws Exception {
        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andExpect(header("x-api-key", "test-key"))
                .andExpect(jsonPath("$.model").value("claude-haiku-5-5"))
                .andExpect(jsonPath("$.output_config.format.type").value("json_schema"))
                .andRespond(withSuccess(anthropicBody("end_turn", ANSWER), MediaType.APPLICATION_JSON));

        AnalysisResult result = anthropic().analyse(TICKET);

        assertThat(result.category()).isEqualTo(Category.NETWORK);
        assertThat(result.priority()).isEqualTo(Priority.HIGH);
        assertThat(result.team()).isEqualTo(Team.INFRASTRUCTURE);
        assertThat(result.analyser()).isEqualTo("llm:claude-haiku-5-5");
        server.verify();
    }

    @Test
    void rejectsATruncatedAnswer() throws Exception {
        server.expect(requestTo("https://api.anthropic.com/v1/messages"))
                .andRespond(withSuccess(anthropicBody("max_tokens", "{"), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> anthropic().analyse(TICKET)).isInstanceOf(LlmException.class);
    }

    @Test
    void rejectsAnUnknownCategory() throws Exception {
        server.expect(requestTo("https://api.anthropic.com/v1/messages")).andRespond(withSuccess(
                anthropicBody("end_turn", ANSWER.replace("NETWORK", "COFFEE")), MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> anthropic().analyse(TICKET)).isInstanceOf(LlmException.class);
    }

    @Test
    void letsProviderErrorsPropagateSoTheMessageIsRetried() {
        server.expect(requestTo("https://api.anthropic.com/v1/messages")).andRespond(withServerError());

        assertThatThrownBy(() -> anthropic().analyse(TICKET)).isInstanceOf(RestClientException.class);
    }

    @Test
    void supportsTheChatCompletionsFormat() throws Exception {
        server.expect(requestTo("http://llm.test/v1/chat/completions"))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andRespond(withSuccess(mapper.writeValueAsString(Map.of("choices",
                        List.of(Map.of("message", Map.of("content", ANSWER))))), MediaType.APPLICATION_JSON));
        var client = new OpenAiCompatibleClient(builder, settings("openai", "some-model", "http://llm.test/v1"));

        assertThat(new LlmAnalysisService(client, mapper).analyse(TICKET).category()).isEqualTo(Category.NETWORK);
    }

    private LlmAnalysisService anthropic() {
        var client = new AnthropicClient(builder, settings("anthropic", "", ""), mapper);
        return new LlmAnalysisService(client, mapper);
    }

    private static AiProperties.Llm settings(String provider, String model, String baseUrl) {
        return new AiProperties.Llm(provider, "test-key", model, baseUrl, Duration.ofSeconds(1));
    }

    private String anthropicBody(String stopReason, String text) throws Exception {
        return mapper.writeValueAsString(Map.of("stop_reason", stopReason,
                "content", List.of(Map.of("type", "text", "text", text))));
    }
}

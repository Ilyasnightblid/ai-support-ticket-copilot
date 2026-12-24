package com.ilyas.copilot.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.ilyas.copilot.domain.Category;
import com.ilyas.copilot.domain.Priority;
import com.ilyas.copilot.domain.Team;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LocalAnalysisServiceTest {

    private final LocalAnalysisService analyser = new LocalAnalysisService();

    @ParameterizedTest
    @CsvSource({
            "Password reset, I cannot sign in to my account,        ACCOUNT_ACCESS,  IDENTITY",
            "Invoice problem, We need a refund for this payment,    BILLING,         FINANCE",
            "App crash, There is a bug and an error message,        BUG,             APPLICATION",
            "VPN issue, The network connection keeps dropping,      NETWORK,         INFRASTRUCTURE",
            "Laptop screen, The monitor of my computer is black,    HARDWARE,        WORKPLACE_IT",
            "Feature request, It would be nice to have dark mode,   FEATURE_REQUEST, PRODUCT",
            "Hello, I would like to talk to somebody,               GENERAL,         SERVICE_DESK"
    })
    void classifiesAndRoutes(String title, String description, Category category, Team team) {
        AnalysisResult result = analyse(title, description);

        assertThat(result.category()).isEqualTo(category);
        assertThat(result.team()).isEqualTo(team);
    }

    @Test
    void ratesAWideOutageAsCritical() {
        assertThat(analyse("Outage", "Production is down for everyone, this is urgent").priority())
                .isEqualTo(Priority.CRITICAL);
    }

    @Test
    void ratesARelaxedRequestAsLow() {
        assertThat(analyse("Small idea", "No rush, it would be nice to have this").priority())
                .isEqualTo(Priority.LOW);
    }

    @Test
    void doesNotCountANegatedUrgencyWord() {
        assertThat(analyse("Printer", "The printer is noisy but it is not urgent").priority())
                .isEqualTo(Priority.LOW);
    }

    @Test
    void summaryKeepsTheTitleAndTheMostRelevantSentence() {
        String summary = analyse("Billing question",
                "Good morning to you all. We were charged twice on the last invoice. Thanks.").summary();

        assertThat(summary).isEqualTo("Billing question. We were charged twice on the last invoice.");
    }

    @Test
    void summaryIsBounded() {
        assertThat(analyse("Long one", "the invoice ".repeat(100)).summary()).hasSizeLessThanOrEqualTo(300);
    }

    @Test
    void draftGreetsByFirstNameAndNeverAsksForSecrets() {
        String draft = analyse("Password reset", "I cannot sign in to my account").draftReply();

        assertThat(draft).startsWith("Hello Lea,").contains("do not send us your password");
    }

    @Test
    void isDeterministic() {
        assertThat(analyse("VPN", "VPN is slow")).isEqualTo(analyse("VPN", "VPN is slow"));
    }

    private AnalysisResult analyse(String title, String description) {
        return analyser.analyse(new TicketText(title, description, "Lea Martin"));
    }
}

package com.ilyas.copilot.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ilyas.copilot.config.JwtProperties;
import io.jsonwebtoken.security.WeakKeyException;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static JwtService service(String secret, Duration ttl) {
        return new JwtService(new JwtProperties(secret, ttl));
    }

    @Test
    void verifiesItsOwnToken() {
        JwtService jwt = service("", Duration.ofMinutes(5));

        assertThat(jwt.verify(jwt.issue(42L))).contains(42L);
    }

    @Test
    void rejectsForeignExpiredAndMalformedTokens() {
        JwtService jwt = service("", Duration.ofMinutes(5));

        assertThat(jwt.verify(service("", Duration.ofMinutes(5)).issue(42L))).isEmpty();
        JwtService expired = service("", Duration.ofMinutes(-1));
        assertThat(expired.verify(expired.issue(42L))).isEmpty();
        assertThat(jwt.verify("not-a-token")).isEmpty();
    }

    @Test
    void refusesAShortSecret() {
        assertThatThrownBy(() -> service("too-short", Duration.ofMinutes(5)))
                .isInstanceOf(WeakKeyException.class);
    }
}

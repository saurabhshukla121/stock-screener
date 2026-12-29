package com.stockscreener.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.stockscreener.api.config.AppProperties;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class TokenCipherTest {
    private final TokenCipher cipher = new TokenCipher(new AppProperties(
            new AppProperties.Cognito("ap-south-1", "pool", "client", "secret"),
            new AppProperties.Session(
                    "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
                    Duration.ofHours(12), Duration.ofDays(7), Duration.ofMinutes(5), "session", false),
            new AppProperties.Security(List.of("http://localhost:3000"))));

    @Test
    void ciphertextUsesRandomNoncesAndRoundTrips() {
        String first = cipher.encrypt("sensitive-token");
        String second = cipher.encrypt("sensitive-token");

        assertThat(first).isNotEqualTo(second);
        assertThat(cipher.decrypt(first)).isEqualTo("sensitive-token");
        assertThat(cipher.decrypt(second)).isEqualTo("sensitive-token");
    }
}

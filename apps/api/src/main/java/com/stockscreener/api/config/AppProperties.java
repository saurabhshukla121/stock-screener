package com.stockscreener.api.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Cognito cognito, Session session, Security security) {
    public record Cognito(String region, String userPoolId, String clientId, String clientSecret) {
        public String issuer() {
            return "https://cognito-idp.%s.amazonaws.com/%s".formatted(region, userPoolId);
        }
    }

    public record Session(
            String encryptionKey,
            Duration idleTimeout,
            Duration absoluteTimeout,
            Duration challengeTimeout,
            String cookieName,
            boolean cookieSecure) {
    }

    public record Security(List<String> allowedOrigins) {
    }
}

package com.stockscreener.identity;

import java.time.Instant;

public record ProviderSession(
        String issuer,
        String subject,
        String providerUsername,
        String email,
        boolean emailVerified,
        String accessToken,
        String refreshToken,
        String idToken,
        Instant accessTokenExpiresAt,
        boolean mfaEnabled) {
}

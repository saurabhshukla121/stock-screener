package com.stockscreener.api.identity;

import java.time.Instant;
import java.util.UUID;

public record StoredSession(
        UUID id,
        UUID userId,
        String email,
        boolean emailVerified,
        boolean mfaEnabled,
        String tokenHash,
        String csrfHash,
        String accessTokenCiphertext,
        String refreshTokenCiphertext,
        String providerUsername,
        Instant accessTokenExpiresAt,
        Instant createdAt,
        Instant lastSeenAt,
        Instant idleExpiresAt,
        Instant absoluteExpiresAt,
        Instant revokedAt,
        String deviceLabel) {
    public boolean expiredAt(Instant instant) {
        return revokedAt != null || !idleExpiresAt.isAfter(instant) || !absoluteExpiresAt.isAfter(instant);
    }
}

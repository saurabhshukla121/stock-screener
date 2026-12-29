package com.stockscreener.api.identity;

import java.time.Instant;
import java.util.UUID;

public record StoredChallenge(
        UUID id,
        String tokenHash,
        String email,
        String providerStateCiphertext,
        Instant createdAt,
        Instant expiresAt,
        Instant consumedAt) {
}

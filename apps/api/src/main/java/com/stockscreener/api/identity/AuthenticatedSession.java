package com.stockscreener.api.identity;

import java.util.UUID;

public record AuthenticatedSession(
        UUID sessionId,
        UserAccount user,
        String csrfHash,
        String rawAccessToken,
        String rawRefreshToken,
        String providerUsername) {
}

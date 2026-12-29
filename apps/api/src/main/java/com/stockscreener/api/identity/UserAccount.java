package com.stockscreener.api.identity;

import java.util.UUID;

public record UserAccount(UUID id, String email, boolean emailVerified, boolean mfaEnabled) {
}

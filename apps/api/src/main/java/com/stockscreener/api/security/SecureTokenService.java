package com.stockscreener.api.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class SecureTokenService {
    private static final int SECRET_BYTES = 32;
    private final SecureRandom secureRandom = new SecureRandom();

    public IssuedToken issue() {
        UUID id = UUID.randomUUID();
        byte[] secret = new byte[SECRET_BYTES];
        secureRandom.nextBytes(secret);
        String encodedSecret = Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        return new IssuedToken(id, id + "." + encodedSecret, hash(encodedSecret));
    }

    public String issueCsrfToken() {
        byte[] secret = new byte[SECRET_BYTES];
        secureRandom.nextBytes(secret);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
    }

    public Optional<PresentedToken> parse(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return Optional.empty();
        int separator = rawToken.indexOf('.');
        if (separator < 1 || separator == rawToken.length() - 1) return Optional.empty();
        try {
            UUID id = UUID.fromString(rawToken.substring(0, separator));
            String secret = rawToken.substring(separator + 1);
            return Optional.of(new PresentedToken(id, hash(secret)));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    public String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    public boolean matches(String expectedHash, String actualHash) {
        return MessageDigest.isEqual(
                expectedHash.getBytes(StandardCharsets.US_ASCII),
                actualHash.getBytes(StandardCharsets.US_ASCII));
    }

    public record IssuedToken(UUID id, String rawToken, String tokenHash) {
    }

    public record PresentedToken(UUID id, String tokenHash) {
    }
}

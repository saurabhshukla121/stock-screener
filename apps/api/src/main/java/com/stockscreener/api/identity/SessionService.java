package com.stockscreener.api.identity;

import com.stockscreener.api.config.AppProperties;
import com.stockscreener.api.security.SecureTokenService;
import com.stockscreener.api.security.TokenCipher;
import com.stockscreener.identity.IdentityProvider;
import com.stockscreener.identity.ProviderSession;
import com.stockscreener.identity.TotpEnrollment;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionService {
    private static final Logger LOGGER = LoggerFactory.getLogger(SessionService.class);
    private static final Duration TOUCH_INTERVAL = Duration.ofMinutes(5);
    private final JdbcIdentityStore store;
    private final SecureTokenService tokens;
    private final TokenCipher cipher;
    private final IdentityProvider provider;
    private final AppProperties properties;
    private final Clock clock;

    public SessionService(
            JdbcIdentityStore store,
            SecureTokenService tokens,
            TokenCipher cipher,
            IdentityProvider provider,
            AppProperties properties,
            Clock clock) {
        this.store = store;
        this.tokens = tokens;
        this.cipher = cipher;
        this.provider = provider;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public CreatedSession create(ProviderSession providerSession, String userAgent) {
        Instant now = clock.instant();
        UserAccount user = store.provisionUser(providerSession, now);
        SecureTokenService.IssuedToken sessionToken = tokens.issue();
        String csrfToken = tokens.issueCsrfToken();
        StoredSession stored = new StoredSession(
                sessionToken.id(),
                user.id(),
                user.email(),
                user.emailVerified(),
                user.mfaEnabled(),
                sessionToken.tokenHash(),
                tokens.hash(csrfToken),
                cipher.encrypt(providerSession.accessToken()),
                cipher.encrypt(providerSession.refreshToken()),
                providerSession.providerUsername(),
                providerSession.accessTokenExpiresAt(),
                now,
                now,
                now.plus(properties.session().idleTimeout()),
                now.plus(properties.session().absoluteTimeout()),
                null,
                deviceLabel(userAgent));
        store.insertSession(stored);
        store.audit(user.id(), stored.id(), "SESSION_CREATED", "SUCCEEDED", null, now);
        return new CreatedSession(user, new SessionTokens(sessionToken.rawToken(), csrfToken), stored.id());
    }

    public Optional<AuthenticatedSession> authenticate(String rawToken) {
        Instant now = clock.instant();
        return tokens.parse(rawToken).flatMap(presented -> store.findSession(presented.id()).flatMap(stored -> {
            if (!tokens.matches(stored.tokenHash(), presented.tokenHash()) || stored.expiredAt(now)) return Optional.empty();
            if (stored.lastSeenAt().plus(TOUCH_INTERVAL).isBefore(now)) {
                Instant idleExpiry = min(now.plus(properties.session().idleTimeout()), stored.absoluteExpiresAt());
                store.touchSession(stored.id(), now, idleExpiry);
            }
            return Optional.of(toAuthenticated(stored));
        }));
    }

    public List<SessionView> list(AuthenticatedSession current) {
        Instant now = clock.instant();
        return store.listActiveSessions(current.user().id(), now).stream()
                .map(session -> new SessionView(
                        session.id(), session.id().equals(current.sessionId()), session.createdAt(),
                        session.lastSeenAt(), session.absoluteExpiresAt(), session.deviceLabel()))
                .toList();
    }

    public boolean revoke(AuthenticatedSession current, UUID sessionId) {
        if (current.sessionId().equals(sessionId)) throw new CurrentSessionRevocationException();
        Optional<StoredSession> target = store.findSession(sessionId)
                .filter(session -> session.userId().equals(current.user().id()))
                .filter(session -> !session.expiredAt(clock.instant()));
        if (target.isEmpty()) return false;
        revokeProviderTokenBestEffort(cipher.decrypt(target.get().refreshTokenCiphertext()), sessionId);
        int changed = store.revokeSession(sessionId, current.user().id(), clock.instant());
        if (changed == 1) store.audit(current.user().id(), current.sessionId(), "SESSION_REVOKED", "SUCCEEDED", null, clock.instant());
        return changed == 1;
    }

    public void logout(AuthenticatedSession current) {
        revokeProviderTokenBestEffort(current.rawRefreshToken(), current.sessionId());
        store.revokeSession(current.sessionId(), current.user().id(), clock.instant());
        store.audit(current.user().id(), current.sessionId(), "LOGOUT", "SUCCEEDED", null, clock.instant());
    }

    public TotpEnrollment startTotp(AuthenticatedSession current) {
        AuthenticatedSession withValidToken = validAccessToken(current);
        return provider.startTotpEnrollment(withValidToken.rawAccessToken(), current.user().email());
    }

    public void confirmTotp(AuthenticatedSession current, String code) {
        AuthenticatedSession withValidToken = validAccessToken(current);
        provider.confirmTotpEnrollment(withValidToken.rawAccessToken(), code);
        store.markMfaEnabled(current.user().id(), clock.instant());
        store.audit(current.user().id(), current.sessionId(), "TOTP_ENABLED", "SUCCEEDED", null, clock.instant());
    }

    private AuthenticatedSession validAccessToken(AuthenticatedSession current) {
        StoredSession stored = store.findSession(current.sessionId()).orElseThrow();
        if (stored.accessTokenExpiresAt().isAfter(clock.instant().plusSeconds(30))) return current;
        if (current.rawRefreshToken() == null) throw new SessionRefreshException();
        ProviderSession refreshed = provider.refresh(current.providerUsername(), current.rawRefreshToken());
        String refreshToken = refreshed.refreshToken() == null ? current.rawRefreshToken() : refreshed.refreshToken();
        store.updateProviderTokens(
                current.sessionId(), cipher.encrypt(refreshed.accessToken()), cipher.encrypt(refreshToken), refreshed.accessTokenExpiresAt());
        return new AuthenticatedSession(
                current.sessionId(), current.user(), current.csrfHash(), refreshed.accessToken(), refreshToken, current.providerUsername());
    }

    private void revokeProviderTokenBestEffort(String refreshToken, UUID sessionId) {
        if (refreshToken == null || refreshToken.isBlank()) return;
        try {
            provider.revokeRefreshToken(refreshToken);
        } catch (RuntimeException exception) {
            LOGGER.warn("Cognito refresh-token revocation failed for application session {}", sessionId, exception);
        }
    }

    private AuthenticatedSession toAuthenticated(StoredSession stored) {
        return new AuthenticatedSession(
                stored.id(),
                new UserAccount(stored.userId(), stored.email(), stored.emailVerified(), stored.mfaEnabled()),
                stored.csrfHash(),
                cipher.decrypt(stored.accessTokenCiphertext()),
                cipher.decrypt(stored.refreshTokenCiphertext()),
                stored.providerUsername());
    }

    private static Instant min(Instant first, Instant second) {
        return first.isBefore(second) ? first : second;
    }

    private static String deviceLabel(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) return "Unknown browser";
        String browser = userAgent.contains("Edg/") ? "Edge"
                : userAgent.contains("Firefox/") ? "Firefox"
                : userAgent.contains("Chrome/") ? "Chrome"
                : userAgent.contains("Safari/") ? "Safari"
                : "Browser";
        String os = userAgent.contains("Windows") ? "Windows"
                : userAgent.contains("Mac OS") ? "macOS"
                : userAgent.contains("iPhone") ? "iPhone"
                : userAgent.contains("Android") ? "Android"
                : userAgent.contains("Linux") ? "Linux"
                : "Unknown device";
        return browser + " on " + os;
    }

    public record CreatedSession(UserAccount user, SessionTokens tokens, UUID sessionId) {
    }

    public record SessionView(
            UUID id, boolean current, Instant createdAt, Instant lastSeenAt, Instant expiresAt, String deviceLabel) {
    }

    public static final class CurrentSessionRevocationException extends RuntimeException {
    }

    public static final class SessionRefreshException extends RuntimeException {
    }
}

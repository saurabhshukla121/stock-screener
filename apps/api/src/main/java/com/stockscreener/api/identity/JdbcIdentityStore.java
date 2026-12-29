package com.stockscreener.api.identity;

import com.stockscreener.identity.ProviderSession;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JdbcIdentityStore {
    private final JdbcClient jdbc;

    public JdbcIdentityStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public UserAccount provisionUser(ProviderSession provider, Instant now) {
        Optional<UserAccount> existing = jdbc.sql("""
                        SELECT u.id, u.normalized_email, u.email_verified, u.mfa_enabled
                        FROM iam.users u
                        JOIN iam.external_identities e ON e.user_id = u.id
                        WHERE e.issuer = :issuer AND e.subject = :subject AND u.status = 'ACTIVE'
                        """)
                .param("issuer", provider.issuer())
                .param("subject", provider.subject())
                .query(this::mapUser)
                .optional();

        if (existing.isPresent()) {
            UserAccount current = existing.get();
            jdbc.sql("""
                            UPDATE iam.users
                            SET normalized_email = :email,
                                email_verified = :verified,
                                mfa_enabled = :mfa,
                                updated_at = :now
                            WHERE id = :id
                            """)
                    .param("email", provider.email())
                    .param("verified", provider.emailVerified())
                    .param("mfa", provider.mfaEnabled())
                    .param("now", Timestamp.from(now))
                    .param("id", current.id())
                    .update();
            return new UserAccount(current.id(), provider.email(), provider.emailVerified(), provider.mfaEnabled());
        }

        UUID userId = UUID.randomUUID();
        jdbc.sql("""
                        INSERT INTO iam.users
                            (id, normalized_email, email_verified, mfa_enabled, status, created_at, updated_at)
                        VALUES
                            (:id, :email, :verified, :mfa, 'ACTIVE', :now, :now)
                        """)
                .param("id", userId)
                .param("email", provider.email())
                .param("verified", provider.emailVerified())
                .param("mfa", provider.mfaEnabled())
                .param("now", Timestamp.from(now))
                .update();
        jdbc.sql("""
                        INSERT INTO iam.external_identities
                            (user_id, issuer, subject, provider_username, email_at_link, linked_at)
                        VALUES
                            (:userId, :issuer, :subject, :providerUsername, :email, :now)
                        """)
                .param("userId", userId)
                .param("issuer", provider.issuer())
                .param("subject", provider.subject())
                .param("providerUsername", provider.providerUsername())
                .param("email", provider.email())
                .param("now", Timestamp.from(now))
                .update();
        return new UserAccount(userId, provider.email(), provider.emailVerified(), provider.mfaEnabled());
    }

    public void insertSession(StoredSession session) {
        jdbc.sql("""
                        INSERT INTO iam.sessions
                            (id, user_id, token_hash, csrf_hash, access_token_ciphertext,
                             refresh_token_ciphertext, provider_username, access_token_expires_at,
                             created_at, last_seen_at, idle_expires_at, absolute_expires_at,
                             revoked_at, device_label)
                        VALUES
                            (:id, :userId, :tokenHash, :csrfHash, :accessToken, :refreshToken,
                             :providerUsername, :accessExpires, :created, :lastSeen, :idleExpires,
                             :absoluteExpires, :revoked, :deviceLabel)
                        """)
                .param("id", session.id())
                .param("userId", session.userId())
                .param("tokenHash", session.tokenHash())
                .param("csrfHash", session.csrfHash())
                .param("accessToken", session.accessTokenCiphertext())
                .param("refreshToken", session.refreshTokenCiphertext())
                .param("providerUsername", session.providerUsername())
                .param("accessExpires", Timestamp.from(session.accessTokenExpiresAt()))
                .param("created", Timestamp.from(session.createdAt()))
                .param("lastSeen", Timestamp.from(session.lastSeenAt()))
                .param("idleExpires", Timestamp.from(session.idleExpiresAt()))
                .param("absoluteExpires", Timestamp.from(session.absoluteExpiresAt()))
                .param("revoked", session.revokedAt() == null ? null : Timestamp.from(session.revokedAt()))
                .param("deviceLabel", session.deviceLabel())
                .update();
    }

    public Optional<StoredSession> findSession(UUID sessionId) {
        return jdbc.sql("""
                        SELECT s.*, u.normalized_email, u.email_verified, u.mfa_enabled
                        FROM iam.sessions s
                        JOIN iam.users u ON u.id = s.user_id
                        WHERE s.id = :id AND u.status = 'ACTIVE'
                        """)
                .param("id", sessionId)
                .query(this::mapSession)
                .optional();
    }

    public void touchSession(UUID sessionId, Instant lastSeen, Instant idleExpires) {
        jdbc.sql("UPDATE iam.sessions SET last_seen_at = :seen, idle_expires_at = :idle WHERE id = :id AND revoked_at IS NULL")
                .param("seen", Timestamp.from(lastSeen))
                .param("idle", Timestamp.from(idleExpires))
                .param("id", sessionId)
                .update();
    }

    public void updateProviderTokens(UUID sessionId, String accessToken, String refreshToken, Instant accessExpires) {
        jdbc.sql("""
                        UPDATE iam.sessions
                        SET access_token_ciphertext = :access,
                            refresh_token_ciphertext = :refresh,
                            access_token_expires_at = :expires
                        WHERE id = :id AND revoked_at IS NULL
                        """)
                .param("access", accessToken)
                .param("refresh", refreshToken)
                .param("expires", Timestamp.from(accessExpires))
                .param("id", sessionId)
                .update();
    }

    public void markMfaEnabled(UUID userId, Instant now) {
        jdbc.sql("UPDATE iam.users SET mfa_enabled = TRUE, updated_at = :now WHERE id = :id")
                .param("now", Timestamp.from(now))
                .param("id", userId)
                .update();
    }

    public List<StoredSession> listActiveSessions(UUID userId, Instant now) {
        return jdbc.sql("""
                        SELECT s.*, u.normalized_email, u.email_verified, u.mfa_enabled
                        FROM iam.sessions s
                        JOIN iam.users u ON u.id = s.user_id
                        WHERE s.user_id = :userId
                          AND s.revoked_at IS NULL
                          AND s.idle_expires_at > :now
                          AND s.absolute_expires_at > :now
                        ORDER BY s.last_seen_at DESC
                        """)
                .param("userId", userId)
                .param("now", Timestamp.from(now))
                .query(this::mapSession)
                .list();
    }

    public int revokeSession(UUID sessionId, UUID ownerId, Instant now) {
        return jdbc.sql("""
                        UPDATE iam.sessions SET revoked_at = :now
                        WHERE id = :id AND user_id = :ownerId AND revoked_at IS NULL
                        """)
                .param("now", Timestamp.from(now))
                .param("id", sessionId)
                .param("ownerId", ownerId)
                .update();
    }

    public void insertChallenge(StoredChallenge challenge) {
        jdbc.sql("""
                        INSERT INTO iam.auth_challenges
                            (id, token_hash, normalized_email, challenge_type, provider_state_ciphertext,
                             created_at, expires_at, consumed_at)
                        VALUES
                            (:id, :tokenHash, :email, 'TOTP_SIGN_IN', :providerState, :created, :expires, NULL)
                        """)
                .param("id", challenge.id())
                .param("tokenHash", challenge.tokenHash())
                .param("email", challenge.email())
                .param("providerState", challenge.providerStateCiphertext())
                .param("created", Timestamp.from(challenge.createdAt()))
                .param("expires", Timestamp.from(challenge.expiresAt()))
                .update();
    }

    public Optional<StoredChallenge> findActiveChallenge(UUID id, Instant now) {
        return jdbc.sql("""
                        SELECT id, token_hash, normalized_email, provider_state_ciphertext, created_at, expires_at, consumed_at
                        FROM iam.auth_challenges
                        WHERE id = :id AND consumed_at IS NULL AND expires_at > :now
                        """)
                .param("id", id)
                .param("now", Timestamp.from(now))
                .query((rs, row) -> new StoredChallenge(
                        rs.getObject("id", UUID.class),
                        rs.getString("token_hash"),
                        rs.getString("normalized_email"),
                        rs.getString("provider_state_ciphertext"),
                        instant(rs, "created_at"),
                        instant(rs, "expires_at"),
                        nullableInstant(rs, "consumed_at")))
                .optional();
    }

    public boolean markChallengeConsumed(UUID id, Instant now) {
        int changed = jdbc.sql("UPDATE iam.auth_challenges SET consumed_at = :now WHERE id = :id AND consumed_at IS NULL")
                .param("now", Timestamp.from(now))
                .param("id", id)
                .update();
        return changed == 1;
    }

    public void audit(UUID actor, UUID sessionId, String action, String outcome, String reason, Instant now) {
        jdbc.sql("""
                        INSERT INTO ops.audit_logs
                            (id, occurred_at, actor_user_id, session_id, action, outcome, reason_code)
                        VALUES
                            (:id, :now, :actor, :sessionId, :action, :outcome, :reason)
                        """)
                .param("id", UUID.randomUUID())
                .param("now", Timestamp.from(now))
                .param("actor", actor)
                .param("sessionId", sessionId)
                .param("action", action)
                .param("outcome", outcome)
                .param("reason", reason)
                .update();
    }

    private UserAccount mapUser(ResultSet rs, int row) throws SQLException {
        return new UserAccount(
                rs.getObject("id", UUID.class),
                rs.getString("normalized_email"),
                rs.getBoolean("email_verified"),
                rs.getBoolean("mfa_enabled"));
    }

    private StoredSession mapSession(ResultSet rs, int row) throws SQLException {
        return new StoredSession(
                rs.getObject("id", UUID.class),
                rs.getObject("user_id", UUID.class),
                rs.getString("normalized_email"),
                rs.getBoolean("email_verified"),
                rs.getBoolean("mfa_enabled"),
                rs.getString("token_hash"),
                rs.getString("csrf_hash"),
                rs.getString("access_token_ciphertext"),
                rs.getString("refresh_token_ciphertext"),
                rs.getString("provider_username"),
                instant(rs, "access_token_expires_at"),
                instant(rs, "created_at"),
                instant(rs, "last_seen_at"),
                instant(rs, "idle_expires_at"),
                instant(rs, "absolute_expires_at"),
                nullableInstant(rs, "revoked_at"),
                rs.getString("device_label"));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        return rs.getTimestamp(column).toInstant();
    }

    private static Instant nullableInstant(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }
}

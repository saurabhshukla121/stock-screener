CREATE SCHEMA IF NOT EXISTS iam;
CREATE SCHEMA IF NOT EXISTS ops;

CREATE TABLE iam.users (
    id UUID PRIMARY KEY,
    normalized_email VARCHAR(320) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT users_status_check CHECK (status IN ('ACTIVE', 'LOCKED', 'DELETION_PENDING', 'DELETED'))
);

CREATE UNIQUE INDEX users_active_email_unique
    ON iam.users (normalized_email);

CREATE TABLE iam.external_identities (
    user_id UUID NOT NULL REFERENCES iam.users(id),
    issuer VARCHAR(512) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    provider_username VARCHAR(255) NOT NULL,
    email_at_link VARCHAR(320) NOT NULL,
    linked_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (issuer, subject)
);

CREATE INDEX external_identities_user_idx ON iam.external_identities (user_id);

CREATE TABLE iam.sessions (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES iam.users(id),
    token_hash VARCHAR(64) NOT NULL,
    csrf_hash VARCHAR(64) NOT NULL,
    access_token_ciphertext TEXT NOT NULL,
    refresh_token_ciphertext TEXT,
    provider_username VARCHAR(255) NOT NULL,
    access_token_expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    last_seen_at TIMESTAMP WITH TIME ZONE NOT NULL,
    idle_expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    absolute_expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    device_label VARCHAR(120) NOT NULL,
    CONSTRAINT session_token_hash_unique UNIQUE (token_hash)
);

CREATE INDEX sessions_active_user_idx ON iam.sessions (user_id, revoked_at, absolute_expires_at);

CREATE TABLE iam.auth_challenges (
    id UUID PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    normalized_email VARCHAR(320) NOT NULL,
    challenge_type VARCHAR(32) NOT NULL,
    provider_state_ciphertext TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    consumed_at TIMESTAMP WITH TIME ZONE,
    CONSTRAINT challenge_type_check CHECK (challenge_type IN ('TOTP_SIGN_IN'))
);

CREATE INDEX auth_challenges_expiry_idx ON iam.auth_challenges (expires_at, consumed_at);

CREATE TABLE ops.audit_logs (
    id UUID PRIMARY KEY,
    occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,
    actor_user_id UUID,
    session_id UUID,
    action VARCHAR(100) NOT NULL,
    outcome VARCHAR(24) NOT NULL,
    reason_code VARCHAR(80),
    request_id VARCHAR(100),
    safe_metadata TEXT,
    CONSTRAINT audit_outcome_check CHECK (outcome IN ('SUCCEEDED', 'FAILED', 'DENIED'))
);

CREATE INDEX audit_logs_actor_time_idx ON ops.audit_logs (actor_user_id, occurred_at);
CREATE INDEX audit_logs_action_time_idx ON ops.audit_logs (action, occurred_at);

package com.stockscreener.identity;

public final class IdentityProviderFailure extends RuntimeException {
    private final Reason reason;

    public IdentityProviderFailure(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public IdentityProviderFailure(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason reason() {
        return reason;
    }

    public enum Reason {
        INVALID_CREDENTIALS,
        INVALID_CODE,
        EXPIRED_CODE,
        UNCONFIRMED_ACCOUNT,
        ACCOUNT_EXISTS,
        PASSWORD_POLICY,
        RATE_LIMITED,
        INVALID_CHALLENGE,
        UNAVAILABLE
    }
}

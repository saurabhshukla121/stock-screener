package com.stockscreener.api.identity;

import com.stockscreener.api.config.AppProperties;
import com.stockscreener.api.security.SecureTokenService;
import com.stockscreener.api.security.TokenCipher;
import com.stockscreener.identity.IdentityProvider;
import com.stockscreener.identity.IdentityProviderFailure;
import com.stockscreener.identity.ProviderSession;
import com.stockscreener.identity.ProviderSignInResult;
import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import org.springframework.stereotype.Service;

@Service
public class AuthenticationService {
    private final IdentityProvider provider;
    private final SessionService sessions;
    private final JdbcIdentityStore store;
    private final SecureTokenService tokens;
    private final TokenCipher cipher;
    private final AppProperties properties;
    private final Clock clock;

    public AuthenticationService(
            IdentityProvider provider,
            SessionService sessions,
            JdbcIdentityStore store,
            SecureTokenService tokens,
            TokenCipher cipher,
            AppProperties properties,
            Clock clock) {
        this.provider = provider;
        this.sessions = sessions;
        this.store = store;
        this.tokens = tokens;
        this.cipher = cipher;
        this.properties = properties;
        this.clock = clock;
    }

    public void register(String email, char[] password) {
        try {
            provider.register(email, password);
        } catch (IdentityProviderFailure failure) {
            if (failure.reason() != IdentityProviderFailure.Reason.ACCOUNT_EXISTS) throw failure;
            // Preserve a non-enumerating response. Existing users can sign in or recover their password.
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    public void confirmRegistration(String email, String code) {
        provider.confirmRegistration(email, code);
    }

    public void resendConfirmation(String email) {
        try {
            provider.resendConfirmation(email);
        } catch (IdentityProviderFailure failure) {
            if (failure.reason() != IdentityProviderFailure.Reason.INVALID_CREDENTIALS) throw failure;
        }
    }

    public SignInOutcome signIn(String email, char[] password, String userAgent) {
        try {
            ProviderSignInResult result = provider.signIn(email, password);
            if (result instanceof ProviderSignInResult.Authenticated authenticated) {
                return new SignInOutcome.Authenticated(sessions.create(authenticated.session(), userAgent));
            }
            ProviderSignInResult.TotpRequired totp = (ProviderSignInResult.TotpRequired) result;
            SecureTokenService.IssuedToken challengeToken = tokens.issue();
            Instant now = clock.instant();
            store.insertChallenge(new StoredChallenge(
                    challengeToken.id(),
                    challengeToken.tokenHash(),
                    totp.email(),
                    cipher.encrypt(totp.providerChallenge()),
                    now,
                    now.plus(properties.session().challengeTimeout()),
                    null));
            return new SignInOutcome.TotpRequired(challengeToken.rawToken());
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    public SessionService.CreatedSession confirmTotpSignIn(String rawChallengeToken, String code, String userAgent) {
        SecureTokenService.PresentedToken presented = tokens.parse(rawChallengeToken)
                .orElseThrow(InvalidAuthenticationChallengeException::new);
        Instant now = clock.instant();
        StoredChallenge challenge = store.findActiveChallenge(presented.id(), now)
                .filter(stored -> tokens.matches(stored.tokenHash(), presented.tokenHash()))
                .orElseThrow(InvalidAuthenticationChallengeException::new);
        ProviderSession providerSession = provider.confirmTotpSignIn(
                challenge.email(), cipher.decrypt(challenge.providerStateCiphertext()), code);
        if (!store.markChallengeConsumed(challenge.id(), now)) throw new InvalidAuthenticationChallengeException();
        return sessions.create(providerSession, userAgent);
    }

    public void requestPasswordReset(String email) {
        try {
            provider.requestPasswordReset(email);
        } catch (IdentityProviderFailure failure) {
            if (failure.reason() != IdentityProviderFailure.Reason.INVALID_CREDENTIALS) throw failure;
        }
    }

    public void confirmPasswordReset(String email, String code, char[] password) {
        try {
            provider.confirmPasswordReset(email, code, password);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    public sealed interface SignInOutcome permits SignInOutcome.Authenticated, SignInOutcome.TotpRequired {
        record Authenticated(SessionService.CreatedSession session) implements SignInOutcome {
        }

        record TotpRequired(String challengeToken) implements SignInOutcome {
        }
    }

    public static final class InvalidAuthenticationChallengeException extends RuntimeException {
    }
}

package com.stockscreener.api;

import com.stockscreener.identity.IdentityProvider;
import com.stockscreener.identity.IdentityProviderFailure;
import com.stockscreener.identity.IdentityProviderFailure.Reason;
import com.stockscreener.identity.ProviderSession;
import com.stockscreener.identity.ProviderSignInResult;
import com.stockscreener.identity.TotpEnrollment;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Runs the real HTTP API against the test database and a deterministic identity provider. */
@TestConfiguration(proxyBeanMethods = false)
public class BrowserAuthTestApplication {
    public static void main(String[] args) {
        new SpringApplicationBuilder(StockScreenerApiApplication.class, BrowserAuthTestApplication.class)
                .run("--server.address=127.0.0.1", "--server.port=18080");
    }

    @Bean
    @Primary
    IdentityProvider browserIdentityProvider() {
        return new BrowserIdentityProvider();
    }

    private static final class BrowserIdentityProvider implements IdentityProvider {
        private final Map<String, Account> accounts = new ConcurrentHashMap<>();
        private final Map<String, String> challenges = new ConcurrentHashMap<>();
        private final Map<String, String> accessTokens = new ConcurrentHashMap<>();
        private final Map<String, String> refreshTokens = new ConcurrentHashMap<>();

        @Override
        public void register(String email, char[] password) {
            if (accounts.putIfAbsent(email, new Account(new String(password), false, false)) != null) {
                throw failure(Reason.ACCOUNT_EXISTS);
            }
        }

        @Override
        public void confirmRegistration(String email, String code) {
            checkCode(code, "111111");
            Account account = account(email);
            accounts.put(email, new Account(account.password(), true, account.mfa()));
        }

        @Override
        public void resendConfirmation(String email) {
            account(email);
        }

        @Override
        public ProviderSignInResult signIn(String email, char[] password) {
            Account account = account(email);
            if (!account.password().equals(new String(password))) throw failure(Reason.INVALID_CREDENTIALS);
            if (!account.verified()) throw failure(Reason.UNCONFIRMED_ACCOUNT);
            if (account.mfa()) {
                String challenge = UUID.randomUUID().toString();
                challenges.put(challenge, email);
                return new ProviderSignInResult.TotpRequired(email, challenge);
            }
            return new ProviderSignInResult.Authenticated(session(email));
        }

        @Override
        public ProviderSession confirmTotpSignIn(String email, String providerChallenge, String code) {
            checkCode(code, "333333");
            if (!challenges.remove(providerChallenge, email)) throw failure(Reason.INVALID_CHALLENGE);
            return session(email);
        }

        @Override
        public void requestPasswordReset(String email) {
            account(email);
        }

        @Override
        public void confirmPasswordReset(String email, String code, char[] newPassword) {
            checkCode(code, "222222");
            Account account = account(email);
            accounts.put(email, new Account(new String(newPassword), account.verified(), account.mfa()));
        }

        @Override
        public ProviderSession refresh(String providerUsername, String refreshToken) {
            String email = refreshTokens.remove(refreshToken);
            if (!providerUsername.equals(email)) throw failure(Reason.INVALID_CREDENTIALS);
            return session(email);
        }

        @Override
        public TotpEnrollment startTotpEnrollment(String accessToken, String accountLabel) {
            account(accessTokens.getOrDefault(accessToken, ""));
            return new TotpEnrollment("JBSWY3DPEHPK3PXP", "otpauth://totp/Test?secret=JBSWY3DPEHPK3PXP");
        }

        @Override
        public void confirmTotpEnrollment(String accessToken, String code) {
            checkCode(code, "333333");
            String email = accessTokens.getOrDefault(accessToken, "");
            Account account = account(email);
            accounts.put(email, new Account(account.password(), account.verified(), true));
        }

        @Override
        public void revokeRefreshToken(String refreshToken) {
            refreshTokens.remove(refreshToken);
        }

        private ProviderSession session(String email) {
            Account account = account(email);
            String access = UUID.randomUUID().toString();
            String refresh = UUID.randomUUID().toString();
            accessTokens.put(access, email);
            refreshTokens.put(refresh, email);
            return new ProviderSession("https://identity.example.test", email, email, email, account.verified(),
                    access, refresh, "test-id-token", Instant.now().plusSeconds(3600), account.mfa());
        }

        private Account account(String email) {
            Account account = accounts.get(email);
            if (account == null) throw failure(Reason.INVALID_CREDENTIALS);
            return account;
        }

        private static void checkCode(String code, String expected) {
            if (!expected.equals(code)) throw failure(Reason.INVALID_CODE);
        }

        private static IdentityProviderFailure failure(Reason reason) {
            return new IdentityProviderFailure(reason, "Browser test identity provider");
        }

        private record Account(String password, boolean verified, boolean mfa) {
        }
    }
}

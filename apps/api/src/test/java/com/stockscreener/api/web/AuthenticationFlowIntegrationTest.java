package com.stockscreener.api.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.stockscreener.identity.IdentityProvider;
import com.stockscreener.identity.ProviderSession;
import com.stockscreener.identity.ProviderSignInResult;
import com.stockscreener.identity.TotpEnrollment;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthenticationFlowIntegrationTest.FakeIdentityConfiguration.class)
class AuthenticationFlowIntegrationTest {
    private static final String ORIGIN = "http://localhost:3000";

    @Autowired
    private MockMvc mvc;

    @BeforeEach
    void clearRecordedProviderCalls() {
        FakeIdentityConfiguration.REVOKED_REFRESH_TOKENS.clear();
    }

    @Test
    void signsInWithOpaqueCookiesAndRequiresCsrfForLogout() throws Exception {
        MvcResult signIn = mvc.perform(post("/api/auth/sign-in")
                        .header("Origin", ORIGIN)
                        .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0) Chrome/140.0")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"investor@example.com","password":"correct-horse-battery-staple"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AUTHENTICATED"))
                .andExpect(jsonPath("$.user.email").value("investor@example.com"))
                .andExpect(cookie().httpOnly("northstar_session", true))
                .andExpect(cookie().httpOnly("XSRF-TOKEN", false))
                .andReturn();

        Cookie session = signIn.getResponse().getCookie("northstar_session");
        Cookie csrf = signIn.getResponse().getCookie("XSRF-TOKEN");
        assertThat(session).isNotNull();
        assertThat(csrf).isNotNull();

        mvc.perform(get("/api/me").cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailVerified").value(true));

        mvc.perform(post("/api/auth/logout").header("Origin", ORIGIN).cookie(session, csrf))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("CSRF_REJECTED"));

        mvc.perform(post("/api/auth/logout")
                        .header("Origin", ORIGIN)
                        .header("X-CSRF-Token", csrf.getValue())
                        .cookie(session, csrf))
                .andExpect(status().isNoContent())
                .andExpect(cookie().maxAge("northstar_session", 0));

        mvc.perform(get("/api/me").cookie(session)).andExpect(status().isUnauthorized());
        assertThat(FakeIdentityConfiguration.REVOKED_REFRESH_TOKENS).containsExactly("refresh-token");
    }

    @Test
    void rejectsCredentialPostsFromUnknownOrigins() throws Exception {
        mvc.perform(post("/api/auth/sign-in")
                        .header("Origin", "https://attacker.example")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"investor@example.com","password":"correct-horse-battery-staple"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ORIGIN_REJECTED"));
    }

    @TestConfiguration
    static class FakeIdentityConfiguration {
        private static final Queue<String> REVOKED_REFRESH_TOKENS = new ConcurrentLinkedQueue<>();

        @Bean
        @Primary
        IdentityProvider fakeIdentityProvider() {
            return new IdentityProvider() {
                @Override
                public void register(String email, char[] password) {
                }

                @Override
                public void confirmRegistration(String email, String confirmationCode) {
                }

                @Override
                public void resendConfirmation(String email) {
                }

                @Override
                public ProviderSignInResult signIn(String email, char[] password) {
                    return new ProviderSignInResult.Authenticated(providerSession(email, "access-token", "refresh-token"));
                }

                @Override
                public ProviderSession confirmTotpSignIn(String email, String providerChallenge, String code) {
                    return providerSession(email, "access-token", "refresh-token");
                }

                @Override
                public void requestPasswordReset(String email) {
                }

                @Override
                public void confirmPasswordReset(String email, String confirmationCode, char[] newPassword) {
                }

                @Override
                public ProviderSession refresh(String providerUsername, String refreshToken) {
                    return providerSession("investor@example.com", "new-access-token", null);
                }

                @Override
                public TotpEnrollment startTotpEnrollment(String accessToken, String accountLabel) {
                    return new TotpEnrollment("SECRET", "otpauth://totp/test");
                }

                @Override
                public void confirmTotpEnrollment(String accessToken, String code) {
                }

                @Override
                public void revokeRefreshToken(String refreshToken) {
                    REVOKED_REFRESH_TOKENS.add(refreshToken);
                }
            };
        }

        private static ProviderSession providerSession(String email, String accessToken, String refreshToken) {
            return new ProviderSession(
                    "https://cognito-idp.ap-south-1.amazonaws.com/ap-south-1_testpool",
                    "subject-123",
                    "provider-user-123",
                    email,
                    true,
                    accessToken,
                    refreshToken,
                    "id-token",
                    Instant.now().plusSeconds(3600),
                    false);
        }
    }
}

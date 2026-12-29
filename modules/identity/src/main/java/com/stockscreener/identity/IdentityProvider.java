package com.stockscreener.identity;

public interface IdentityProvider {
    void register(String email, char[] password);

    void confirmRegistration(String email, String confirmationCode);

    void resendConfirmation(String email);

    ProviderSignInResult signIn(String email, char[] password);

    ProviderSession confirmTotpSignIn(String email, String providerChallenge, String code);

    void requestPasswordReset(String email);

    void confirmPasswordReset(String email, String confirmationCode, char[] newPassword);

    ProviderSession refresh(String providerUsername, String refreshToken);

    TotpEnrollment startTotpEnrollment(String accessToken, String accountLabel);

    void confirmTotpEnrollment(String accessToken, String code);

    void revokeRefreshToken(String refreshToken);
}

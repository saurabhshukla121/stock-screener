package com.stockscreener.identity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ProviderSignInResultTest {
    @Test
    void totpChallengeCarriesNoTokens() {
        ProviderSignInResult result = new ProviderSignInResult.TotpRequired("investor@example.com", "opaque-provider-state");

        assertThat(result).isInstanceOf(ProviderSignInResult.TotpRequired.class);
        assertThat(((ProviderSignInResult.TotpRequired) result).providerChallenge()).isEqualTo("opaque-provider-state");
    }
}

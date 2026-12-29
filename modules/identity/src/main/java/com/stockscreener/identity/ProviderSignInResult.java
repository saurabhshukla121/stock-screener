package com.stockscreener.identity;

public sealed interface ProviderSignInResult permits ProviderSignInResult.Authenticated, ProviderSignInResult.TotpRequired {
    record Authenticated(ProviderSession session) implements ProviderSignInResult {
    }

    record TotpRequired(String email, String providerChallenge) implements ProviderSignInResult {
    }
}

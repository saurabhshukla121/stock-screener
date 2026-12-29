package com.stockscreener.api.identity;

public record SessionTokens(String sessionToken, String csrfToken) {
}

package com.stockscreener.identity;

public record TotpEnrollment(String secret, String setupUri) {
}

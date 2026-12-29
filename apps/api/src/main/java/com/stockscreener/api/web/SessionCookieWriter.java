package com.stockscreener.api.web;

import com.stockscreener.api.config.AppProperties;
import com.stockscreener.api.identity.SessionTokens;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

@Component
public class SessionCookieWriter {
    private final AppProperties properties;

    public SessionCookieWriter(AppProperties properties) {
        this.properties = properties;
    }

    public void write(HttpServletResponse response, SessionTokens tokens) {
        Duration maxAge = properties.session().absoluteTimeout();
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(properties.session().cookieName(), tokens.sessionToken())
                .httpOnly(true)
                .secure(properties.session().cookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build()
                .toString());
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from("XSRF-TOKEN", tokens.csrfToken())
                .httpOnly(false)
                .secure(properties.session().cookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build()
                .toString());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
    }

    public void clear(HttpServletResponse response) {
        expire(response, properties.session().cookieName(), true);
        expire(response, "XSRF-TOKEN", false);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
    }

    private void expire(HttpServletResponse response, String name, boolean httpOnly) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, "")
                .httpOnly(httpOnly)
                .secure(properties.session().cookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ZERO)
                .build()
                .toString());
    }
}

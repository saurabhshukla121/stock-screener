package com.stockscreener.api.security;

import com.stockscreener.api.config.AppProperties;
import com.stockscreener.api.identity.AuthenticatedSession;
import com.stockscreener.api.identity.SessionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class SessionAuthenticationFilter extends OncePerRequestFilter {
    private final SessionService sessions;
    private final AppProperties properties;

    public SessionAuthenticationFilter(SessionService sessions, AppProperties properties) {
        this.sessions = sessions;
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String rawToken = findCookie(request, properties.session().cookieName());
        if (rawToken != null) {
            sessions.authenticate(rawToken).ifPresent(session -> authenticate(request, session));
        }
        chain.doFilter(request, response);
    }

    private static void authenticate(HttpServletRequest request, AuthenticatedSession session) {
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                session, null, java.util.List.of(new SimpleGrantedAuthority("ROLE_USER")));
        authentication.setDetails(request.getRemoteAddr());
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    public static String findCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        return Arrays.stream(cookies)
                .filter(cookie -> name.equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
}

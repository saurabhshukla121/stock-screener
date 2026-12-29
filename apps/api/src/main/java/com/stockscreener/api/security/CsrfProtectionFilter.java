package com.stockscreener.api.security;

import com.stockscreener.api.identity.AuthenticatedSession;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class CsrfProtectionFilter extends OncePerRequestFilter {
    private static final Set<String> SAFE_METHODS = Set.of(
            HttpMethod.GET.name(), HttpMethod.HEAD.name(), HttpMethod.OPTIONS.name());
    private final SecureTokenService tokens;

    public CsrfProtectionFilter(SecureTokenService tokens) {
        this.tokens = tokens;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!SAFE_METHODS.contains(request.getMethod())
                && authentication != null
                && authentication.getPrincipal() instanceof AuthenticatedSession session) {
            String cookieToken = SessionAuthenticationFilter.findCookie(request, "XSRF-TOKEN");
            String headerToken = request.getHeader("X-CSRF-Token");
            boolean equalValues = cookieToken != null && headerToken != null && MessageDigest.isEqual(
                    cookieToken.getBytes(StandardCharsets.UTF_8), headerToken.getBytes(StandardCharsets.UTF_8));
            if (!equalValues || !tokens.matches(session.csrfHash(), tokens.hash(headerToken == null ? "" : headerToken))) {
                ProblemResponseWriter.write(response, 403, "CSRF_REJECTED", "The request could not be verified.");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}

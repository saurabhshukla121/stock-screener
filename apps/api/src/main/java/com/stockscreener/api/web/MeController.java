package com.stockscreener.api.web;

import com.stockscreener.api.identity.AuthenticatedSession;
import com.stockscreener.api.identity.SessionService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class MeController {
    private final SessionService sessions;

    public MeController(SessionService sessions) {
        this.sessions = sessions;
    }

    @GetMapping
    AuthenticationController.UserResponse me(@AuthenticationPrincipal AuthenticatedSession current) {
        return new AuthenticationController.UserResponse(
                current.user().id().toString(),
                current.user().email(),
                current.user().emailVerified(),
                current.user().mfaEnabled());
    }

    @GetMapping("/sessions")
    SessionsResponse listSessions(@AuthenticationPrincipal AuthenticatedSession current) {
        List<SessionResponse> items = sessions.list(current).stream()
                .map(session -> new SessionResponse(
                        session.id(), session.current(), session.createdAt().toString(), session.lastSeenAt().toString(),
                        session.expiresAt().toString(), session.deviceLabel()))
                .toList();
        return new SessionsResponse(items);
    }

    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void revokeSession(@AuthenticationPrincipal AuthenticatedSession current, @PathVariable UUID sessionId) {
        if (!sessions.revoke(current, sessionId)) throw new SessionNotFoundException();
    }

    record SessionsResponse(List<SessionResponse> items) {
    }

    record SessionResponse(
            UUID id,
            boolean current,
            String createdAt,
            String lastSeenAt,
            String expiresAt,
            String deviceLabel) {
    }

    static final class SessionNotFoundException extends RuntimeException {
    }
}

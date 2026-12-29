package com.stockscreener.api.web;

import com.stockscreener.api.identity.AuthenticationService.InvalidAuthenticationChallengeException;
import com.stockscreener.api.identity.SessionService.CurrentSessionRevocationException;
import com.stockscreener.api.identity.SessionService.SessionRefreshException;
import com.stockscreener.identity.IdentityProviderFailure;
import java.net.URI;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(IdentityProviderFailure.class)
    ProblemDetail identityFailure(IdentityProviderFailure failure) {
        return switch (failure.reason()) {
            case INVALID_CREDENTIALS -> problem(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Email or password is incorrect.");
            case INVALID_CODE -> problem(HttpStatus.BAD_REQUEST, "INVALID_CODE", "The security code is incorrect.");
            case EXPIRED_CODE -> problem(HttpStatus.BAD_REQUEST, "EXPIRED_CODE", "The security code has expired. Request a new one.");
            case UNCONFIRMED_ACCOUNT -> problem(HttpStatus.FORBIDDEN, "ACCOUNT_UNCONFIRMED", "Verify your email before signing in.");
            case ACCOUNT_EXISTS -> problem(HttpStatus.ACCEPTED, "CHECK_EMAIL", "Continue using the email already sent to you.");
            case PASSWORD_POLICY -> problem(HttpStatus.UNPROCESSABLE_ENTITY, "PASSWORD_POLICY", "Choose a stronger password that meets all requirements.");
            case RATE_LIMITED -> problem(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "Too many attempts. Wait a moment and try again.");
            case INVALID_CHALLENGE -> problem(HttpStatus.BAD_REQUEST, "UNSUPPORTED_CHALLENGE", "This account requires an unsupported authentication step.");
            case UNAVAILABLE -> problem(HttpStatus.SERVICE_UNAVAILABLE, "IDENTITY_UNAVAILABLE", "Authentication is temporarily unavailable.");
        };
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException exception) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .distinct()
                .collect(Collectors.joining("; "));
        return problem(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", detail);
    }

    @ExceptionHandler(InvalidAuthenticationChallengeException.class)
    ProblemDetail invalidChallenge() {
        return problem(HttpStatus.BAD_REQUEST, "CHALLENGE_EXPIRED", "This sign-in challenge has expired. Sign in again.");
    }

    @ExceptionHandler(CurrentSessionRevocationException.class)
    ProblemDetail currentSession() {
        return problem(HttpStatus.CONFLICT, "CURRENT_SESSION", "Use sign out to revoke the current session.");
    }

    @ExceptionHandler(MeController.SessionNotFoundException.class)
    ProblemDetail sessionNotFound() {
        return problem(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "The session does not exist or is already revoked.");
    }

    @ExceptionHandler(SessionRefreshException.class)
    ProblemDetail refreshFailed() {
        return problem(HttpStatus.UNAUTHORIZED, "SESSION_REAUTHENTICATION_REQUIRED", "Sign in again to continue.");
    }

    private static ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create("https://stockscreener.local/problems/" + code.toLowerCase()));
        problem.setTitle(status.getReasonPhrase());
        problem.setProperty("code", code);
        return problem;
    }
}

package com.stockscreener.api.web;

import com.stockscreener.api.identity.AuthenticatedSession;
import com.stockscreener.api.identity.AuthenticationService;
import com.stockscreener.api.identity.AuthenticationService.SignInOutcome;
import com.stockscreener.api.identity.SessionService;
import com.stockscreener.api.identity.UserAccount;
import com.stockscreener.identity.TotpEnrollment;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthenticationController {
    private final AuthenticationService authentication;
    private final SessionService sessions;
    private final SessionCookieWriter cookies;

    public AuthenticationController(AuthenticationService authentication, SessionService sessions, SessionCookieWriter cookies) {
        this.authentication = authentication;
        this.sessions = sessions;
        this.cookies = cookies;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.ACCEPTED)
    RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        authentication.register(normalize(request.email()), request.password().toCharArray());
        return new RegisterResponse("VERIFICATION_REQUIRED");
    }

    @PostMapping("/confirm-registration")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirmRegistration(@Valid @RequestBody ConfirmationRequest request) {
        authentication.confirmRegistration(normalize(request.email()), request.code());
    }

    @PostMapping("/resend-confirmation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resendConfirmation(@Valid @RequestBody EmailRequest request) {
        authentication.resendConfirmation(normalize(request.email()));
    }

    @PostMapping("/sign-in")
    SignInResponse signIn(
            @Valid @RequestBody SignInRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        SignInOutcome outcome = authentication.signIn(
                normalize(request.email()), request.password().toCharArray(), servletRequest.getHeader("User-Agent"));
        if (outcome instanceof SignInOutcome.TotpRequired totp) {
            return new SignInResponse("TOTP_REQUIRED", totp.challengeToken(), null);
        }
        SessionService.CreatedSession created = ((SignInOutcome.Authenticated) outcome).session();
        cookies.write(servletResponse, created.tokens());
        return authenticated(created.user());
    }

    @PostMapping("/sign-in/totp")
    SignInResponse confirmTotpSignIn(
            @Valid @RequestBody TotpSignInRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {
        SessionService.CreatedSession created = authentication.confirmTotpSignIn(
                request.challengeToken(), request.code(), servletRequest.getHeader("User-Agent"));
        cookies.write(servletResponse, created.tokens());
        return authenticated(created.user());
    }

    @PostMapping("/password-reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void requestPasswordReset(@Valid @RequestBody EmailRequest request) {
        authentication.requestPasswordReset(normalize(request.email()));
    }

    @PostMapping("/password-reset/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirmPasswordReset(@Valid @RequestBody PasswordResetRequest request) {
        authentication.confirmPasswordReset(
                normalize(request.email()), request.code(), request.newPassword().toCharArray());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@AuthenticationPrincipal AuthenticatedSession current, HttpServletResponse response) {
        try {
            sessions.logout(current);
        } finally {
            cookies.clear(response);
        }
    }

    @PostMapping("/mfa/totp/setup")
    TotpSetupResponse startTotp(@AuthenticationPrincipal AuthenticatedSession current) {
        TotpEnrollment enrollment = sessions.startTotp(current);
        return new TotpSetupResponse(enrollment.secret(), enrollment.setupUri());
    }

    @PostMapping("/mfa/totp/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void confirmTotp(@AuthenticationPrincipal AuthenticatedSession current, @Valid @RequestBody TotpCodeRequest request) {
        sessions.confirmTotp(current, request.code());
    }

    private static SignInResponse authenticated(UserAccount user) {
        return new SignInResponse(
                "AUTHENTICATED",
                null,
                new UserResponse(user.id().toString(), user.email(), user.emailVerified(), user.mfaEnabled()));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    record RegisterRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Size(min = 12, max = 256) String password) {
    }

    record RegisterResponse(String status) {
    }

    record EmailRequest(@NotBlank @Email @Size(max = 320) String email) {
    }

    record ConfirmationRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String code) {
    }

    record SignInRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Size(max = 256) String password) {
    }

    record TotpSignInRequest(
            @NotBlank @Size(max = 2048) String challengeToken,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String code) {
    }

    record PasswordResetRequest(
            @NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String code,
            @NotBlank @Size(min = 12, max = 256) String newPassword) {
    }

    record TotpCodeRequest(@NotBlank @Pattern(regexp = "[0-9]{6}") String code) {
    }

    record SignInResponse(String status, String challengeToken, UserResponse user) {
    }

    public record UserResponse(String id, String email, boolean emailVerified, boolean mfaEnabled) {
    }

    record TotpSetupResponse(String secret, String setupUri) {
    }
}

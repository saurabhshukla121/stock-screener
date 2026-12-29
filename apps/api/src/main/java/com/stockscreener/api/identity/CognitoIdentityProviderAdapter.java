package com.stockscreener.api.identity;

import com.stockscreener.api.config.AppProperties;
import com.stockscreener.identity.IdentityProvider;
import com.stockscreener.identity.IdentityProviderFailure;
import com.stockscreener.identity.ProviderSession;
import com.stockscreener.identity.ProviderSignInResult;
import com.stockscreener.identity.TotpEnrollment;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminInitiateAuthRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminInitiateAuthResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AdminRespondToAuthChallengeRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AssociateSoftwareTokenRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AuthFlowType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AuthenticationResultType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ChallengeNameType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CodeMismatchException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.CognitoIdentityProviderException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ConfirmForgotPasswordRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ConfirmSignUpRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ExpiredCodeException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ForgotPasswordRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.GetUserRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.GetUserResponse;
import software.amazon.awssdk.services.cognitoidentityprovider.model.InitiateAuthRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.InvalidPasswordException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.LimitExceededException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.NotAuthorizedException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.ResendConfirmationCodeRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.RevokeTokenRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.SetUserMfaPreferenceRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.SignUpRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.SoftwareTokenMfaSettingsType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.TooManyRequestsException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.AttributeType;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotConfirmedException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UserNotFoundException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.UsernameExistsException;
import software.amazon.awssdk.services.cognitoidentityprovider.model.VerifySoftwareTokenRequest;
import software.amazon.awssdk.services.cognitoidentityprovider.model.VerifySoftwareTokenResponseType;

@Component
public class CognitoIdentityProviderAdapter implements IdentityProvider {
    private static final String SOFTWARE_TOKEN_MFA = "SOFTWARE_TOKEN_MFA";
    private final CognitoIdentityProviderClient client;
    private final AppProperties.Cognito config;
    private final Clock clock;

    public CognitoIdentityProviderAdapter(CognitoIdentityProviderClient client, AppProperties properties, Clock clock) {
        this.client = client;
        this.config = properties.cognito();
        this.clock = clock;
    }

    @Override
    public void register(String email, char[] password) {
        String normalized = normalize(email);
        try {
            client.signUp(SignUpRequest.builder()
                    .clientId(config.clientId())
                    .secretHash(secretHash(normalized))
                    .username(normalized)
                    .password(new String(password))
                    .userAttributes(AttributeType.builder().name("email").value(normalized).build())
                    .build());
        } catch (CognitoIdentityProviderException exception) {
            throw map(exception);
        }
    }

    @Override
    public void confirmRegistration(String email, String confirmationCode) {
        String normalized = normalize(email);
        try {
            client.confirmSignUp(ConfirmSignUpRequest.builder()
                    .clientId(config.clientId())
                    .secretHash(secretHash(normalized))
                    .username(normalized)
                    .confirmationCode(confirmationCode)
                    .build());
        } catch (CognitoIdentityProviderException exception) {
            throw map(exception);
        }
    }

    @Override
    public void resendConfirmation(String email) {
        String normalized = normalize(email);
        try {
            client.resendConfirmationCode(ResendConfirmationCodeRequest.builder()
                    .clientId(config.clientId())
                    .secretHash(secretHash(normalized))
                    .username(normalized)
                    .build());
        } catch (CognitoIdentityProviderException exception) {
            throw map(exception);
        }
    }

    @Override
    public ProviderSignInResult signIn(String email, char[] password) {
        String normalized = normalize(email);
        Map<String, String> parameters = new HashMap<>();
        parameters.put("USERNAME", normalized);
        parameters.put("PASSWORD", new String(password));
        parameters.put("SECRET_HASH", secretHash(normalized));
        try {
            AdminInitiateAuthResponse response = client.adminInitiateAuth(AdminInitiateAuthRequest.builder()
                    .userPoolId(config.userPoolId())
                    .clientId(config.clientId())
                    .authFlow(AuthFlowType.ADMIN_USER_PASSWORD_AUTH)
                    .authParameters(parameters)
                    .build());
            if (response.challengeName() == ChallengeNameType.SOFTWARE_TOKEN_MFA) {
                return new ProviderSignInResult.TotpRequired(normalized, response.session());
            }
            if (response.authenticationResult() == null) {
                throw new IdentityProviderFailure(
                        IdentityProviderFailure.Reason.INVALID_CHALLENGE,
                        "The account requires an unsupported authentication step.");
            }
            return new ProviderSignInResult.Authenticated(toProviderSession(response.authenticationResult()));
        } catch (CognitoIdentityProviderException exception) {
            throw map(exception);
        }
    }

    @Override
    public ProviderSession confirmTotpSignIn(String email, String providerChallenge, String code) {
        String normalized = normalize(email);
        try {
            AuthenticationResultType result = client.adminRespondToAuthChallenge(AdminRespondToAuthChallengeRequest.builder()
                            .userPoolId(config.userPoolId())
                            .clientId(config.clientId())
                            .challengeName(ChallengeNameType.SOFTWARE_TOKEN_MFA)
                            .session(providerChallenge)
                            .challengeResponses(Map.of(
                                    "USERNAME", normalized,
                                    "SOFTWARE_TOKEN_MFA_CODE", code,
                                    "SECRET_HASH", secretHash(normalized)))
                            .build())
                    .authenticationResult();
            if (result == null) {
                throw new IdentityProviderFailure(
                        IdentityProviderFailure.Reason.INVALID_CHALLENGE, "The authentication challenge was not completed.");
            }
            return toProviderSession(result);
        } catch (CognitoIdentityProviderException exception) {
            throw map(exception);
        }
    }

    @Override
    public void requestPasswordReset(String email) {
        String normalized = normalize(email);
        try {
            client.forgotPassword(ForgotPasswordRequest.builder()
                    .clientId(config.clientId())
                    .secretHash(secretHash(normalized))
                    .username(normalized)
                    .build());
        } catch (CognitoIdentityProviderException exception) {
            throw map(exception);
        }
    }

    @Override
    public void confirmPasswordReset(String email, String confirmationCode, char[] newPassword) {
        String normalized = normalize(email);
        try {
            client.confirmForgotPassword(ConfirmForgotPasswordRequest.builder()
                    .clientId(config.clientId())
                    .secretHash(secretHash(normalized))
                    .username(normalized)
                    .confirmationCode(confirmationCode)
                    .password(new String(newPassword))
                    .build());
        } catch (CognitoIdentityProviderException exception) {
            throw map(exception);
        }
    }

    @Override
    public ProviderSession refresh(String providerUsername, String refreshToken) {
        try {
            AuthenticationResultType result = client.initiateAuth(InitiateAuthRequest.builder()
                            .clientId(config.clientId())
                            .authFlow(AuthFlowType.REFRESH_TOKEN_AUTH)
                            .authParameters(Map.of(
                                    "REFRESH_TOKEN", refreshToken,
                                    "SECRET_HASH", secretHash(providerUsername)))
                            .build())
                    .authenticationResult();
            return toProviderSession(result);
        } catch (CognitoIdentityProviderException exception) {
            throw map(exception);
        }
    }

    @Override
    public TotpEnrollment startTotpEnrollment(String accessToken, String accountLabel) {
        try {
            String secret = client.associateSoftwareToken(AssociateSoftwareTokenRequest.builder().accessToken(accessToken).build()).secretCode();
            String issuer = encode("Northstar Research");
            String label = encode("Northstar Research:" + accountLabel);
            String uri = "otpauth://totp/%s?secret=%s&issuer=%s&algorithm=SHA1&digits=6&period=30"
                    .formatted(label, encode(secret), issuer);
            return new TotpEnrollment(secret, uri);
        } catch (CognitoIdentityProviderException exception) {
            throw map(exception);
        }
    }

    @Override
    public void confirmTotpEnrollment(String accessToken, String code) {
        try {
            var verification = client.verifySoftwareToken(VerifySoftwareTokenRequest.builder()
                    .accessToken(accessToken)
                    .userCode(code)
                    .friendlyDeviceName("Northstar authenticator")
                    .build());
            if (verification.status() != VerifySoftwareTokenResponseType.SUCCESS) {
                throw new IdentityProviderFailure(IdentityProviderFailure.Reason.INVALID_CODE, "The authenticator code is incorrect.");
            }
            client.setUserMFAPreference(SetUserMfaPreferenceRequest.builder()
                    .accessToken(accessToken)
                    .softwareTokenMfaSettings(SoftwareTokenMfaSettingsType.builder().enabled(true).preferredMfa(true).build())
                    .build());
        } catch (CognitoIdentityProviderException exception) {
            throw map(exception);
        }
    }

    @Override
    public void revokeRefreshToken(String refreshToken) {
        try {
            client.revokeToken(RevokeTokenRequest.builder()
                    .clientId(config.clientId())
                    .clientSecret(config.clientSecret())
                    .token(refreshToken)
                    .build());
        } catch (NotAuthorizedException ignored) {
            // An expired/revoked token is already in the requested state.
        } catch (CognitoIdentityProviderException exception) {
            throw map(exception);
        }
    }

    private ProviderSession toProviderSession(AuthenticationResultType result) {
        if (result == null || result.accessToken() == null) {
            throw new IdentityProviderFailure(IdentityProviderFailure.Reason.UNAVAILABLE, "Cognito returned no access token.");
        }
        GetUserResponse user = client.getUser(GetUserRequest.builder().accessToken(result.accessToken()).build());
        Map<String, String> attributes = user.userAttributes().stream()
                .collect(java.util.stream.Collectors.toMap(AttributeType::name, AttributeType::value, (first, ignored) -> first));
        String subject = attributes.get("sub");
        String email = attributes.get("email");
        if (subject == null || email == null) {
            throw new IdentityProviderFailure(IdentityProviderFailure.Reason.UNAVAILABLE, "Cognito user is missing required attributes.");
        }
        int expiresIn = result.expiresIn() == null ? 3600 : result.expiresIn();
        return new ProviderSession(
                config.issuer(),
                subject,
                user.username(),
                normalize(email),
                Boolean.parseBoolean(attributes.getOrDefault("email_verified", "false")),
                result.accessToken(),
                result.refreshToken(),
                result.idToken(),
                Instant.now(clock).plusSeconds(expiresIn),
                user.userMFASettingList().contains(SOFTWARE_TOKEN_MFA));
    }

    private String secretHash(String username) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(config.clientSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal((username + config.clientId()).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(digest);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to calculate Cognito client secret hash", exception);
        }
    }

    private static IdentityProviderFailure map(CognitoIdentityProviderException exception) {
        IdentityProviderFailure.Reason reason = exception instanceof NotAuthorizedException || exception instanceof UserNotFoundException
                ? IdentityProviderFailure.Reason.INVALID_CREDENTIALS
                : exception instanceof UserNotConfirmedException
                        ? IdentityProviderFailure.Reason.UNCONFIRMED_ACCOUNT
                        : exception instanceof UsernameExistsException
                                ? IdentityProviderFailure.Reason.ACCOUNT_EXISTS
                                : exception instanceof CodeMismatchException
                                        ? IdentityProviderFailure.Reason.INVALID_CODE
                                        : exception instanceof ExpiredCodeException
                                                ? IdentityProviderFailure.Reason.EXPIRED_CODE
                                                : exception instanceof InvalidPasswordException
                                                        ? IdentityProviderFailure.Reason.PASSWORD_POLICY
                                                        : exception instanceof TooManyRequestsException || exception instanceof LimitExceededException
                                                                ? IdentityProviderFailure.Reason.RATE_LIMITED
                                                                : IdentityProviderFailure.Reason.UNAVAILABLE;
        return new IdentityProviderFailure(reason, "Cognito authentication request failed", exception);
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}

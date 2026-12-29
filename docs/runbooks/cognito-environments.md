# Cognito environment runbook

## Decisions

- Amazon Cognito Essentials is the identity provider in development and production.
- Development and production Cognito resources are hosted in `ap-south-1` (Mumbai).
- Each environment has an isolated user pool, app client, signing keys and client secret.
- The application provides custom screens. Spring is the confidential Cognito client and handles credentials only in request memory.
- Passwords remain owned by Cognito and are never persisted or logged by the application.
- The browser receives an opaque application-session cookie plus a CSRF token. Cognito access and refresh tokens are encrypted in PostgreSQL.
- TOTP MFA is optional for users. SMS MFA is disabled.

## Local development

1. Apply `infra/terraform/cognito` to the development AWS account/state.
2. Read the generated secret through an approved developer role and populate the local environment variables named in `.env.example`.
3. Generate a unique Base64-encoded 32-byte AES key for `APP_SESSION_ENCRYPTION_KEY`. Never reuse the production key.
4. Set `APP_COOKIE_SECURE=false` and `APP_SESSION_COOKIE_NAME=northstar_session` only for local HTTP.
5. Use synthetic test identities; never copy production users into the development pool.

## Production

- Set `APP_COOKIE_SECURE=true` and `APP_SESSION_COOKIE_NAME=__Host-northstar_session`.
- Inject Cognito values and the session-encryption key through ECS task secrets, not image or Terraform outputs.
- Use an SES-verified domain for verification and recovery messages.
- Alarm on authentication throttling, recovery spikes, repeated TOTP failures and Cognito service errors.
- Rotate the app-client secret by creating a replacement client, deploying dual-client support, draining sessions and deleting the old client.

## Lost TOTP device

The first release does not silently downgrade MFA. A user who loses the enrolled authenticator must use an audited support-recovery procedure. Until that procedure has identity-verification controls and tests, support must escalate rather than disabling the factor directly.

## Rollback

Application rollback must preserve the identity/session schema. Cognito user pools are not destroyed during application rollback. Revoke affected sessions, restore the prior API image, and keep provider/client identifiers unchanged.

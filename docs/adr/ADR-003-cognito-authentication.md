# ADR-003: Cognito identity with server-owned application sessions

- Status: Accepted
- Date: 2026-09-27

## Context

The product needs verified email, recovery, optional MFA, revocable sessions and custom user-facing authentication screens. The production platform is AWS. Clerk's free plan does not include production MFA, and a paid Clerk plan is explicitly out of scope.

## Decision

Use Amazon Cognito Essentials in `ap-south-1` (Mumbai) for both development and production, with separate user pools. Configure email/password authentication, email verification and recovery, optional TOTP MFA, no SMS MFA, a confidential app client and user-existence error suppression.

Custom React screens call same-origin Spring endpoints. A React Router loader checks `/api/me` before rendering the protected workspace. Spring invokes Cognito using server-side authentication APIs, provisions the internal user by `(issuer, subject)`, encrypts Cognito tokens at rest, and issues an opaque random session cookie. Unsafe authenticated requests require an exact allowed origin plus a double-submit CSRF token tied to the session record.

Application authorization, entitlements, consents and audit records remain in PostgreSQL. Cognito groups and mutable custom claims are not the domain authorization source.

## Consequences

- Cognito remains the only password and MFA authority; the application never persists passwords.
- Custom screens add flow and challenge-handling work compared with managed login.
- The API transiently receives credentials over TLS and must never log request bodies.
- Session revocation is immediate in the application. Its corresponding Cognito refresh token is revoked on a best-effort basis, so signing out one device does not invalidate unrelated sessions.
- Lost-TOTP recovery requires an audited operational process before public launch.
- Production email delivery requires SES setup and monitoring.

# Security, Privacy, Compliance and Threat Model

## Scope and assumptions

This is an engineering threat model, not legal advice or a certification. It assumes a public internet service, individual user accounts, U.S. securities data, India-based users, external data/LLM/email providers, uploaded CSVs and hostile public documents. It excludes brokerage/order execution by design.

Security gates are required before private beta. Disclaimers do not compensate for weak authorization, unlawful data use or advisory conduct.

## Trust boundaries and sensitive assets

```mermaid
flowchart LR
    B[Untrusted browser] -->|TLS + session/CSRF| E[WAF/edge]
    E --> W[Web/BFF]
    W -->|service auth + user context| A[API trust boundary]
    A --> D[(Private domain data)]
    A --> R[(Ephemeral cache)]
    P[Untrusted providers/webhooks/docs] --> F[Restricted fetch/ingest boundary]
    F --> Q[Quarantine + sandbox parse]
    Q --> D
    A --> G[AI policy gateway]
    G --> L[External LLM boundary]
    A --> N[Notification provider boundary]
    K[KMS/Secrets Manager] --> A
    K --> F
```

Critical assets:

- account/session/identity and MFA recovery;
- portfolio, transactions, watchlists, alerts, conversations and import files;
- provider/API/OIDC/email/payment credentials and future broker OAuth tokens;
- licensed market/news/transcript data and entitlement rules;
- source documents, embeddings, prompts/tool outputs and citations;
- valuation/accounting models, data lineage, audit and deletion ledgers;
- infrastructure, CI signing keys, artifacts, backups and logs.

## Data classification

| Class | Examples | Minimum controls |
|---|---|---|
| Restricted secrets | refresh tokens, provider keys, session hashes, KMS material | Secrets Manager/KMS, envelope encryption, never logs/analytics/LLM, least-role access, rotation |
| Sensitive personal/financial | email, portfolio/transactions, import, conversation, IP/device risk | encryption, purpose/owner authorization, retention limits, redaction, audited support access |
| Licensed restricted | real-time/derived market data, article body, transcripts, identifiers | rights/entitlement ABAC, geographic/use controls, attribution, contract retention/deletion |
| Internal | model configs, incidents, provider status, non-sensitive aggregate metrics | authenticated least privilege, no public indexing |
| Public | approved marketing copy, public issuer metadata/links | integrity controls, CSP, cache policy |

Classification travels through events and data exports. “Public source” does not automatically mean unrestricted redistribution or model use.

## Identity and session strategy

### Recommendation

- Use standards-based OIDC with a managed/approved identity provider or a mature security framework; do not hand-roll password storage, token validation or account recovery.
- Browser receives an opaque, high-entropy session cookie: `Secure`, `HttpOnly`, `SameSite=Lax` (or stricter where flows allow), host-only, short idle and bounded absolute lifetime.
- Store only a one-way session/token hash server-side with user, issue/expiry, auth strength, rotation family, device/risk metadata and revoke state. Rotate on login, privilege change, reauthentication and refresh; detect replay and revoke family.
- Same-site state-changing requests require CSRF token/origin validation in addition to SameSite. OAuth state/nonce/PKCE are mandatory.
- Admin and sensitive support roles require phishing-resistant MFA where available, step-up authentication, short sessions and just-in-time scoped elevation with reason/ticket.
- User MFA model is ready at P0; enable TOTP/passkeys based on risk/product decision. Recovery codes are hashed, one-time and separately protected.
- Rate-limit and monitor login, magic-link, verification, reset, enrollment, recovery and session enumeration. Responses do not reveal account existence.

## Authorization model

Combine RBAC for staff capabilities with ABAC/resource policy:

```text
allow only if:
authenticated session is valid
AND action is allowed by role
AND resource.owner == current user (or explicit JIT support grant)
AND entitlement(data product, use, latency, geography, time) permits field/action
AND consent/purpose permits processing
AND resource/data status is not legally restricted/deleted
```

- Every repository query for user data includes owner/authorized scope. UI route guards are convenience only.
- Tool calls, SSE subscriptions, exports, signed object access and background jobs repeat authorization at execution time.
- Support impersonation is avoided. If support view is needed, issue a read-only, time-bounded grant that shows a banner, requires reason/ticket/approval and audits every access.
- Admin APIs are separate routes/scopes; no user can self-assign roles/plans/entitlements.
- Deny by default when entitlement service is unavailable for restricted/premium/licensed data.

## Token and secret protection

- AWS Secrets Manager stores service/provider secrets; KMS customer-managed keys with narrowly scoped decrypt permissions. Workloads use IAM roles, not static AWS keys.
- Future external-account OAuth refresh tokens use envelope encryption: random DEK per connection/version, AES-256-GCM with context `(user, connection, provider, purpose)`, DEK encrypted by KMS KEK. Ciphertext, nonce/tag, encrypted DEK and key version are stored separately from display metadata.
- Rotation supports dual-read/new-write, background rewrap and revocation. Decrypt actions emit security audit metrics without secret/plaintext.
- Never store user’s INDmoney password, MPIN, OTP or TOTP seed. Never place secrets in URLs, command lines, crash dumps, tracing attributes, client bundles or CI logs.
- Provider request logs hash/redact authorization, cookies, emails, portfolio content and article/document bodies.

## Threat register and controls

| Threat | Attack path/impact | Prevent/detect/respond controls | Verification |
|---|---|---|---|
| Account takeover/session theft | Credential stuffing, link theft, XSS, stolen cookie, refresh replay → portfolio/research exposure | OIDC/strong auth, MFA/passkeys, secure cookies, rotation/replay detection, CSP, short/admin sessions, device/risk notification, session list/revoke | Auth abuse tests; replay test; XSS/CSP scan; incident exercise |
| Credential/token leakage | Logs, frontend, CI, DB read, support export → provider/user compromise | Secrets Manager, envelope encryption, workload IAM, log DLP, secret scanning, egress controls, rotation/revocation runbooks | Repository/history/container/log scans; key-rotation drill |
| Broken object-level authorization | Change IDs/cursors/SSE topics/tool args → cross-user watchlist/portfolio/chat/import access | Owner-scoped repositories, policy middleware, signed query-bound cursors, opaque IDs, 404 behavior, reauth on async job | Generated authorization matrix; negative integration/E2E tests on every route |
| Entitlement bypass | Direct API/cache/event/export accesses licensed or real-time data | Server ABAC, field filtering, contract rights catalog, cache keys include entitlement/source, event classification, export policy | Plan/user/source matrix; cache poisoning tests; license audit |
| CSRF/CORS abuse | Cross-site state mutation/session use | SameSite cookie, CSRF token, Origin/Referer checks, strict exact-origin CORS with credentials only where necessary | Automated cross-origin tests |
| XSS/content injection | Malicious news/filing/issuer text or user labels execute in UI | Escape-by-default React, sanitized allowlist renderer, no raw HTML, strict CSP/nonces, safe external link attributes, separate document viewer origin if needed | DOM/static scanners; malicious fixture suite |
| SSRF | News/document URL redirects/DNS rebinding reach metadata/private services | Source manifest/host allowlist, HTTPS, DNS resolve and recheck, block private/link-local/metadata ranges, redirect cap, egress proxy/firewall, size/type/time limits, no user arbitrary fetch | SSRF suite including IPv6, decimal IP, redirect, rebinding simulation |
| Malicious HTML/PDF/archive/file | Parser exploit, decompression bomb, macros/JS, polyglot, CSV formula | Quarantine, magic-byte/MIME, AV, page/size/ratio limits, no macros/scripts, sandbox/no network/low privileges/read-only FS, patched parser, CSV formula neutralization on exports | Fuzz/corpus tests, bomb/polyglot fixtures, sandbox escape review |
| Prompt injection/tool escalation | Document instructs model to reveal data/call tools; citation spoof | Untrusted evidence channel, allowlisted typed read-only tools, server auth per call, no arbitrary HTTP/SQL, DLP, claim/citation validator, iteration/budget limit | Adversarial eval; cross-user/exfiltration canary must be zero |
| LLM provider data leakage | Prompts include PII/licensed text or retained/trained externally | Data minimization/redaction, contractual no-training/retention, region/subprocessor review, AI gateway, content logging off, approved corpus rights | DPA/contract gate; prompt-sampling metadata audit |
| Provider webhook spoof/replay | Fake news/action/status creates alerts or positions | Prefer polling/cursors where appropriate; TLS + signature/mTLS, timestamp/nonce tolerance, raw-body verification, IP allowlist only supplementary, idempotency and schema validation | Signed fixture/replay/old timestamp tests; key rotation |
| Ingestion poisoning/schema drift | Malformed/extreme values corrupt metrics/alerts | Schema/unit/range/sequence checks, quarantine, source lineage, canary comparisons, cursor hold, corrections/replay | Golden provider fixtures, property tests, reconciliation alarms |
| Alert/email abuse | Create alert storms, email bombing, header/template injection, unsubscribe forgery | Per-user/subject/channel caps, verified recipient, throttles/cooldowns/digests, escaped fixed templates, signed purpose tokens, SES complaint/bounce suppression, abuse monitoring | Load/abuse tests; unsubscribe/replay tests; complaint runbook |
| Import/CSV abuse | Oversize file, formula injection, parser confusion, duplicate/replay causes wrong ledger | Size/row/type limits, streaming parser, encoding/date/decimal confirmation, quarantine, hash/idempotency, preview/reconciliation, neutralize formula exports | Fuzz/malicious CSV suite; double-commit test |
| Supply-chain compromise | Malicious dependency/action/image/model artifact | Lockfiles, allowlisted registries, provenance/SLSA where feasible, signed images/SBOM, Dependabot/scans, pinned CI actions by digest, minimal images, artifact promotion | CI gates, admission verification, emergency update exercise |
| Privilege/insider abuse | Staff views user finances or changes flags/data | Least privilege, JIT elevation, segregation/two-person approval for critical changes, immutable central audit, periodic access review, break-glass alerts | Quarterly review; audit integrity and break-glass drill |
| PII in logs/analytics | Email, portfolio, prompts, IPs copied into broad telemetry | Structured logging allowlist, tokenization/truncation, no bodies by default, telemetry RBAC/retention, safe error contracts, vendor analytics consent | Automated log scans with synthetic canaries; access review |
| Backup/export exposure | Unencrypted snapshots/exports, stale deleted data | KMS encryption, separate backup account, locked-down restore, expiring signed download, deletion ledger replay, lifecycle and restore audit | Restore drill; expired URL test; post-restore deletion replay |
| DoS/cost exhaustion | Market-open flood, RAG loops, expensive screens, connection abuse | WAF/rate/concurrency limits, query budgets, queue backpressure, circuit breakers, autoscaling ceilings, per-user/provider/LLM budgets and kill switches | Load/soak/chaos/cost alarm test |

## Browser and API hardening

- TLS 1.2+ (prefer 1.3), HSTS preload-ready, secure cipher policy and automated certificate renewal.
- CSP starts in report-only then enforcing: default none/self as needed; script nonces/hashes; no `unsafe-eval`; restrictive `connect-src`, `frame-ancestors 'none'` (or approved), `object-src 'none'`, `base-uri 'none'`.
- `X-Content-Type-Options: nosniff`, strict `Referrer-Policy`, `Permissions-Policy`, frame protections and cache controls for sensitive pages.
- CORS is same-origin by default; never wildcard with credentials. Webhooks are separate unauthenticated-by-session endpoints with provider authentication.
- Validate request body/field count/depth/size, identifiers, filter AST complexity, date ranges and sort fields. Parameterized queries only.
- Rate limits are layered by IP risk, session/user, plan, endpoint cost, concurrent jobs/SSE, and provider downstream budget. Return stable `429`/retry time.
- Sensitive mutations require recent authentication and/or explicit confirmation: email/MFA change, all-session revoke, data export/delete, external account connect and critical admin action.

## Infrastructure and network controls

- Separate production/staging/development/security-log AWS accounts; SCPs prevent public data stores, disabled logging and unsupported regions.
- Public exposure only CloudFront/WAF/ALB. Application/data stores are private; security groups reference roles/groups, not broad CIDRs.
- VPC endpoints for AWS services; NAT/egress proxy with domain/IP policy for providers. Ingestion/fetch/parser/AI gateway use distinct roles and egress.
- RDS/Redis/S3/SQS encryption with KMS, automated backups, point-in-time recovery and least IAM. Redis is not a secret/system-of-record store.
- CloudTrail/config/guard/security findings centralize in a protected log account. WAF, auth, KMS decrypt, role changes, public-policy changes and high-severity data events alert.
- Containers run non-root, read-only FS where possible, no privilege, dropped capabilities, resource limits, signed immutable images and patched minimal bases.

## Privacy lifecycle

### Purpose and minimization

Create a processing inventory mapping field → purpose → lawful/consent basis → recipients/subprocessors → region → retention → deletion/export behavior. Do not collect age, income, risk tolerance, precise location or tax identifiers unless an approved feature truly requires them.

Analytics defaults to first-party aggregate events without portfolio values, tickers tied to identity, prompt bodies or email. Consent for optional analytics/marketing is separate from service delivery.

### User controls

- Export: machine-readable profile, preferences, watchlists, alerts, portfolio ledger, conversations/citations and consent history subject to third-party license restrictions. Async archive is encrypted, short-lived, single-user authorized and audited.
- Delete: reauthenticated request, cooling/recovery only if legally allowed, job status, downstream/cache/search/vector/object deletion, revoked sessions/tokens and completion evidence.
- Consent withdrawal: stops future optional processing and triggers data action defined by purpose; it does not fabricate deletion of legally required records.
- Correction: profile/preferences editable; posted financial ledger corrected by reversal/replacement to preserve audit.

### Proposed retention baseline requiring legal approval

| Data | Baseline |
|---|---|
| Active user profile/preferences | Account life; delete/pseudonymize after request and required hold |
| Sessions/auth security events | Active + 90 days; security/audit aggregates longer as approved |
| Watchlists/alerts | Account life; 30-day soft-delete recovery |
| Portfolio ledger | Account life + approved post-delete legal/support window; user export before purge |
| Raw portfolio CSV | 7–30 days, earliest practical; parsed ledger independent |
| Conversations/message content | 30 days default or user-controlled/account policy; citations/tool audit minimized separately |
| Provider raw data/docs/news | Contract-specific; rights catalog and lifecycle enforce |
| Alert evaluations | Proposed 13 months; deliveries/audit 24 months; legal review |
| Operational logs/traces | 30–90 days hot, aggregates longer; no sensitive bodies |
| Backups | PITR 35 days and monthly/DR policy; deletion ledger applied on restore |
| Social data | Contract-minimum; deletion compliance overrides ordinary retention |

## Backups, deletion and restore

- Encrypted automated backups and cross-account copies use separate keys/roles. Production restores only into isolated environment first.
- Quarterly restore test validates consistency, application startup, queues/cursors and RPO/RTO.
- Backups are immutable within retention, so privacy deletion uses a deletion ledger: restored data cannot reenter service until erasure jobs replay. Backups expire rather than being selectively edited unless law/architecture requires otherwise.
- Object versioning/lifecycle and legal holds are explicit; deletion/takedown removes active access immediately and versions per contract/legal process.

## Secure development lifecycle

### Pull request gates

- Code review/owners for security, auth, entitlements, migrations, valuation/accounting and infrastructure.
- Secret scanning, SAST, dependency/license scan, SBOM, IaC/container scanning, unit/property/integration and authorization contract tests.
- Pinned dependencies/actions and lockfiles; exceptions have owner/expiry. Critical exploitable vulnerability blocks release.
- Threat-model delta required for new provider, external fetch, upload, tool, sensitive field, notification channel or admin action.

### Pre-release and continuous

- DAST/API schema fuzzing in staging; manual penetration test before public launch and after material auth/data-boundary change.
- Provider webhook/signature, SSRF, malicious document, prompt injection, BOLA and entitlement bypass suites.
- Dependency/container/base image patch SLA: critical internet-exploitable 24–72h based on exposure; high ≤14 days, documented exceptions.
- Independent review of cryptography/session design and model prompt/data handling.

## Audit design

Audit events include actor (user/service/admin), auth strength/session, action, resource type/opaque ID, subject user where authorized, outcome, reason/ticket, timestamp, trace/correlation and safe change summary/hash. Never include raw tokens, passwords/OTP/TOTP, API keys, full prompt/document/portfolio payload or unnecessary email.

Mandatory audited events: login/recovery/MFA/session changes, consent/export/delete, entitlement/plan change, provider connection/token action, portfolio import/commit/correction, alert rule and delivery preference, conversation access by staff, admin queries/exports, kill switches, data replay/correction, KMS/key and deployment/role changes.

Audit storage is append-only with integrity/central export controls; read access itself is audited.

## Incident response

1. Detect/classify: security, privacy, licensed-data, provider-quality, AI/citation or financial-calculation incident.
2. Contain: revoke sessions/tokens/roles, rotate keys, open provider/AI/alert kill switch, isolate parser/feed, block export.
3. Preserve minimal evidence under approved hold and chain-of-custody; do not broaden staff access.
4. Assess affected users/data/time, entitlement leakage, inaccurate outputs/alerts and downstream recipients.
5. Notify legal/vendor/users/regulators within applicable contractual/legal windows; communications owner preassigned.
6. Correct/replay with versioned data, show correction notices where user-visible, verify no duplicate effects.
7. Postmortem, control/test update and risk-register closure. Tabletop at least twice yearly; one scenario must cover bad corporate action/portfolio alert, another token/data exfiltration.

## Legal/compliance review gates

Qualified U.S. and India counsel plus data-contract specialists must decide:

- Market-data exchange entitlements, professional/non-professional classification, delayed/real-time display, redistribution, alerts, caching, derived analytics and export.
- News/transcript/article copyright, snippets, link-out, storage, summarization, embeddings, LLM input/output and takedowns.
- SEC filing/exhibit rights and EDGAR fair-access identity/rate policy; FRED third-party series rights/required notice.
- Reddit API/commercial/derived data, deletion, AI/model and user-content rights. Default remains off.
- Investment Adviser/broker-dealer boundaries in the U.S.; paid reports/analytics, personalization, portfolio-aware chat/alerts and “exit zone” language. SEC public guidance notes that advice/reports about securities for compensation can fall within the definition and that publisher exclusions have conditions; disclaimers alone are not a conclusion. [SEC adviser overview](https://www.sec.gov/files/divisions/investment/iaregulation/memoia.htm)
- India advisory/research regulations and cross-border offering, payments, consumer terms and grievance requirements.
- Portfolio performance presentation, benchmark selection, hypothetical/backtested results and marketing claims.
- U.S./India privacy including the Indian Digital Personal Data Protection Act and effective rules/notifications, cross-border processing, processors, children/age, breach and rights workflows. [DPDP Act text](https://www.meity.gov.in/writereaddata/files/Digital%20Personal%20Data%20Protection%20Act%202023.pdf)
- India/U.S. foreign-asset and tax-context copy; Income Tax guidance indicates Schedule FA/FSI/TR considerations for residents, but the product must not decide status or file taxes. [Income Tax guide](https://www.incometax.gov.in/iec/foportal/sites/default/files/2026-02/Step%20by%20Step%20Guide%20FA%20FSI.pdf)
- Email classification/consent, physical-address and opt-out handling across jurisdictions. U.S. CAN-SPAM requirements include accurate headers, opt-out and timely honoring. [FTC guide](https://www.ftc.gov/business-guidance/resources/can-spam-act-compliance-guide-business)
- Electronic communications, records, sanctions/export, accessibility, automatic renewal, billing/refunds and vendor subprocessors.

## Security release criteria

- Authorization matrix has zero cross-user/plan/source leaks across REST, SSE, jobs, exports, object URLs, caches and AI tools.
- Critical threat tests (session replay, SSRF to metadata/private ranges, webhook replay, parser sandbox, prompt exfiltration, entitlement cache poisoning) pass.
- Secrets inventory/rotation, SBOM, critical vulnerability remediation and production access review complete.
- Restore + deletion-ledger replay meets RPO/RTO without reviving deleted active data.
- Incident runbooks/tabletop, security contacts and vendor escalation paths are exercised.
- Legal signs product/data/privacy/email boundary decisions and provider rights catalog matches entitlements/configuration.


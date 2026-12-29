# Repository Audit

## Audit result

**Observed on 2026-09-27:** `D:\Projects\Side Projects\Stock Screener` is an empty directory and is not a Git repository. There is no application architecture to reuse or modify.

The audit used non-mutating inspection:

```powershell
Get-ChildItem -Force
rg --files -uu .
git status --short --branch
git rev-parse --show-toplevel
git log -5 --oneline --decorate
```

Results:

- `Get-ChildItem` and `rg --files -uu` returned no workspace entries.
- Git commands returned `fatal: not a git repository`.
- No root `AGENTS.md` exists in the workspace. The only repository instruction supplied in the task is to provide a technical overview whenever code is changed. This task changes planning documentation only; the final handoff still summarizes the technical documentation changes.

## Existing-state inventory

| Area | Observed state | Consequence |
|---|---|---|
| README/product docs | Absent | This plan becomes the initial source of intent, subject to human approval |
| Frontend/backend source | Absent | Greenfield stack recommendation applies |
| Build manifests/lockfiles | Absent | Versions and package managers require ADRs before scaffolding |
| Database migrations/schema | Absent | Logical model can be designed without migration constraints |
| Tests/fixtures | Absent | Test strategy and fixture conventions must be established at bootstrap |
| CI/CD | Absent | Supply-chain, quality, migration, and deployment gates must be created |
| Docker/local environment | Absent | Local dependency topology must be defined |
| Infrastructure/IaC | Absent | AWS account/environment strategy is a prerequisite |
| Environment templates/secrets | Absent | Secrets contract and local-safe defaults must be defined |
| ADRs | Absent | Initial ADR backlog is created in `docs/plan/adr/README.md` |
| Git history/ownership | Absent | Branch protection, CODEOWNERS, reviews, and release tagging are decisions |

## Constraints that follow from the empty repository

1. File/module paths in the roadmap are **proposed targets**, not current modules.
2. Size estimates include bootstrap work that an existing platform would normally supply.
3. No assumption is made about organization identity provider, cloud account, domains, payment system, or vendor contracts.
4. A working thin slice must precede broad parallel feature work so conventions are proven in code.
5. “Modular monolith” must be enforced structurally; a single undifferentiated Spring package would not satisfy the architecture.

## Recommended repository layout

Use a single repository until team topology or deployment independence proves otherwise:

```text
/
├── apps/
│   ├── web/                         # React TypeScript application built with Vite
│   ├── api/                         # Spring Boot HTTP/SSE runtime
│   ├── worker/                      # Spring Boot queue/job runtime
│   └── ingestion/                   # Spring Boot provider stream/poll runtime
├── modules/                         # Java bounded-context modules
│   ├── identity/
│   ├── security-master/
│   ├── market-data/
│   ├── fundamentals/
│   ├── documents/
│   ├── news-events/
│   ├── valuation/
│   ├── watchlists/
│   ├── alerts/
│   ├── portfolio/
│   ├── ai-research/
│   ├── entitlements/
│   └── audit/
├── contracts/
│   ├── openapi/
│   ├── events/
│   └── provider-fixtures/
├── db/
│   ├── migrations/
│   ├── seeds/
│   └── reconciliation/
├── infra/
│   ├── terraform/
│   ├── docker/
│   ├── observability/
│   └── runbooks/
├── test/
│   ├── e2e/
│   ├── load/
│   ├── chaos/
│   ├── security/
│   └── evaluation/
├── docs/
│   ├── plan/
│   ├── adr/
│   ├── runbooks/
│   └── data-dictionary/
├── .github/workflows/
├── compose.yaml
├── Makefile or justfile
└── README.md
```

If Gradle composite builds become awkward, keep `apps/api`, `apps/worker`, and `apps/ingestion` as bootable modules in a single Gradle multi-project build and the context modules as non-bootable libraries. Contexts must not access another context’s repository package directly; use application ports, published interfaces, or events.

## Proposed conventions to decide before scaffold

| Concern | Recommendation | Decision artifact |
|---|---|---|
| Java build | Gradle Kotlin DSL, Java toolchains pinned to 21, dependency locking | ADR-001 |
| Web package manager | `pnpm` with exact lockfile and workspace scripts | ADR-001 |
| API contract | OpenAPI-first for public web API; generated TS types/client checked for drift | ADR-006 |
| Event contract | JSON Schema in versioned envelopes; compatibility CI | ADR-007 |
| Database migration | Flyway, forward-only production migrations, expand/migrate/contract | ADR-004 |
| IDs | UUIDv7/ULID-style sortable UUIDs internally; provider IDs mapped, never primary | ADR-004 |
| Time | UTC `Instant` in storage/contracts; exchange zone only for calendar interpretation | ADR-004 |
| Money | decimal amount + ISO 4217 currency; never binary float | ADR-004 |
| API errors | RFC 9457 problem details plus stable code and trace ID | ADR-006 |
| Formatting/lint | Spotless/Checkstyle/Error Prone (or equivalent); ESLint/Prettier/TypeScript strict | ADR-001 |
| Testing | JUnit 5, AssertJ, jqwik, Testcontainers; Vitest/RTL/Playwright; Pact or schema contracts | ADR-012 |
| Secrets | AWS Secrets Manager/KMS; local `.env.example` contains names only | ADR-010 |
| Telemetry | OpenTelemetry semantic conventions and correlation IDs end-to-end | ADR-009 |

## Bootstrap acceptance criteria

Before feature work begins:

- One command starts PostgreSQL, Redis, S3-compatible local storage, queue emulator if selected, API, worker, ingestion stub, and web.
- A synthetic instrument/quote passes through provider fixture → ingestion → database/cache → API → dashboard → SSE update.
- An outbox row is published once-effectively to a worker, with deliberate duplicate delivery proving idempotency.
- CI runs formatting, static analysis, unit, module-boundary, schema-contract, migration, integration, dependency/SBOM, secret, and container scans.
- Staging is reproducible from IaC; database restore and secret rotation are exercised.
- No paid provider or live-market dependency is required by tests or local development.

## Gaps to resolve outside the repository

- Legal entity, intended jurisdictions, age eligibility, support and incident contacts.
- AWS organization/accounts, region and disaster-recovery policy.
- Identity provider versus first-party session ownership.
- Data, news, transcript, LLM, email, billing, and analytics vendor contracts.
- Product brand/domain, design system, accessibility ownership.
- On-call coverage and error-budget authority.
- Finance model, subscription tiers, refund/cancellation, tax/VAT/GST handling.


# Architecture Decision Record Backlog

## ADR workflow

- Status: `Proposed` → `Accepted` → `Superseded` or `Rejected`.
- An accepted ADR names decision owners, date, scope, alternatives, consequences, security/compliance/data-rights impact, migration/rollback and review trigger.
- Do not use an ADR to bypass a legal/provider/product approval. Link the signed/approved artifact without copying confidential terms into a broadly readable repository.
- Material changes to identity, rights, persistence, calculation, event semantics, AI or provider source require an ADR before implementation or as an explicitly time-bounded emergency follow-up.

## Template

Create `NNNN-short-title.md`:

```markdown
# ADR-NNNN: Decision title

- Status: Proposed
- Date: YYYY-MM-DD
- Owners: roles/names
- Decision scope: environments/modules/data products
- Related requirements/risks: IDs

## Context and decision drivers

Observed facts, constraints, scale, rights, SLO, cost and unresolved points.

## Options considered

For each: architecture, benefits, costs, failure modes, security/privacy/licensing and exit path.

## Decision

Concrete choice, boundaries, configuration/version and what is explicitly not decided.

## Consequences

Positive, negative, operational ownership, skill/cost and future constraints.

## Implementation and validation

Modules/contracts/migrations, acceptance tests, telemetry/SLO and rollout.

## Rollback/migration

How to reverse or move without losing rights, history or correctness.

## Review triggers

Measured scale, incident, contract/terms, team or technology conditions that reopen it.
```

## Initial ADR backlog

| ADR | Decision | Status | Must close before | Key evidence/owner |
|---|---|---|---|---|
| ADR-001 | Monorepo layout, Gradle Kotlin DSL, pnpm, versions, lint/static/package locking | Proposed | Scaffold | Platform lead; repository audit |
| ADR-002 | Modular monolith boundaries and deployable API/worker/ingestion runtime profiles | Proposed | Scaffold/context code | Architecture + context owners; extraction criteria |
| ADR-003 | Cognito, custom screens, server-owned session/CSRF, optional TOTP | Accepted | Identity implementation | User decision 2026-09-27; see `docs/adr/ADR-003-cognito-authentication.md` |
| ADR-004 | PostgreSQL schemas, UUID/time/money/bitemporal/versioning and Flyway migration policy | Proposed | First migration | Data architecture/domain owners |
| ADR-005 | Native PostgreSQL partitions versus TimescaleDB and tick-retention exclusion | Proposed | Market storage | Data/SRE benchmark and managed extension support |
| ADR-006 | REST/OpenAPI conventions, pagination/errors/idempotency/ETags and browser SSE | Proposed | First API | API/web/market leads |
| ADR-007 | SQS/EventBridge, standard vs FIFO, transactional outbox/inbox/effect and replay | Proposed | Async work | Platform/SRE; duplicate/order/load tests |
| ADR-008 | Primary/secondary market, reference, fundamentals, news and transcript providers | Proposed | Provider adapter production work | Procurement/data/legal scorecard and contracts |
| ADR-009 | PostgreSQL FTS+pgvector hybrid retrieval and measurable OpenSearch extraction gate | Proposed | Document indexing/RAG | Search/AI/data benchmark |
| ADR-010 | AWS account/region/VPC/ECS/RDS/Redis/S3/KMS/Secrets/WAF/DR topology | Proposed | Staging IaC | SRE/security/privacy/cost |
| ADR-011 | Rights catalog and entitlement dimensions (provider/use/latency/geography/history/export/AI) | Proposed | External data display | Data licensing/legal/entitlements owner |
| ADR-012 | Test stack, rights-safe fixtures, virtual clock, provider mock and golden update governance | Proposed | Feature CI | QA/platform/domain reviewers |
| ADR-013 | Valuation model set, input/default sources, applicability and finance governance | Proposed | EP-08 | Finance/model-risk/product/counsel |
| ADR-014 | Portfolio ledger, lot policy, corporate-action allocation, FX and performance methodology | Proposed | EP-09 | Accounting/portfolio/counsel |
| ADR-015 | Approved LLM/embedding/reranker, gateway, retention/no-training, budgets and evaluation gates | Proposed | EP-11 | AI/security/legal/finance |
| ADR-016 | SEC/document fetch, object retention, parser sandbox, safe viewer and citation locator | Proposed | EP-06 | Documents/security/legal |
| ADR-017 | Notification architecture, SES, channel categories, quiet/digest/idempotency/unsubscribe | Proposed | EP-10 email | Alerts/legal/security/SRE |
| ADR-018 | Privacy processing inventory, retention, deletion/export, backup deletion ledger and analytics | Proposed | Production user data | Privacy/legal/security/data |
| ADR-019 | SLOs/error budgets/telemetry retention, cost budgets and release-freeze policy | Proposed | Private beta | SRE/product/finance/security |
| ADR-020 | Feature-flag/kill-switch service and two-person critical changes | Proposed | First provider/AI rollout | Platform/security/release manager |
| ADR-021 | INDmoney U.S. integration decision after official feasibility spike | Proposed/deferred | Any connector | Partnerships/legal/security/portfolio |
| ADR-022 | Social API/data rights and experimental signal architecture | Proposed/deferred | Any social ingest | Legal/ML/privacy/product |
| ADR-023 | Predictive experiment preregistration, target, thresholds and model governance | Proposed/deferred | Any prediction run/display | Model-risk/ML/product/legal |
| ADR-024 | Billing/payment provider and plan/meter/refund/tax integration | Proposed/P1 | Paid launch | Product/finance/legal/security |

## Decisions deliberately not needed for MVP

- Kafka/event streaming platform.
- General microservice decomposition.
- OpenSearch.
- Kubernetes.
- Native mobile application architecture.
- Automated trading/order management.
- Full-market tick lake.
- Social/prediction production serving.

They require a new ADR only after the documented extraction/need criteria are met.

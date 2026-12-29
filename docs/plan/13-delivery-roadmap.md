# Delivery Roadmap

## Estimation convention

Sizes express coordination/complexity, not elapsed days:

- **S:** context-local, known pattern, narrow acceptance surface.
- **M:** one vertical slice across 2–3 layers with moderate integration.
- **L:** several modules/data migrations/providers or high correctness burden.
- **XL:** program-sized or externally gated; must be split before commitment.

Uncertainty is `low`, `medium` or `high`, driven by contracts, data quality, domain ambiguity and external approvals. Team capacity, vendor response and compliance review determine calendar time; the plan intentionally avoids fake day estimates.

## Dependency graph and critical path

```mermaid
flowchart LR
    G[EP-00 governance + rights] --> B[EP-01 platform bootstrap]
    G --> I[EP-02 identity/entitlements]
    B --> I
    B --> S[EP-03 security master]
    G --> M[EP-04 market data]
    S --> M
    I --> W[EP-05 watchlists/search]
    S --> W
    M --> W
    G --> F[EP-06 fundamentals/documents]
    S --> F
    F --> N[EP-07 news/events]
    M --> V[EP-08 valuation]
    F --> V
    S --> P[EP-09 portfolio]
    M --> P
    F --> P
    M --> A[EP-10 alerts]
    N --> A
    V --> A
    P --> A
    F --> R[EP-11 cited RAG]
    N --> R
    V --> R
    I --> R
    W --> H[EP-12 hardening/private beta]
    V --> H
    P --> H
    A --> H
    R --> H
    G --> X[EP-13 INDmoney feasibility]
```

Critical path is provider/legal decisions → bootstrap/security master → market/fundamental/document reliability → user slices → valuation/portfolio/alerts → RAG gate → hardening. EP-13 does not block MVP because CSV/manual are committed fallbacks.

## Phased vertical slices

| Slice | User-visible outcome | Included epics | Exit evidence |
|---|---|---|---|
| 0. Decide | Approved scope, contracts/RFP winner, target market and budget | EP-00, EP-13 spike | Signed decision memo, rights catalog, ADRs, no-go list |
| 1. Trustworthy skeleton | User signs in; admin sees audit/feature/data status; synthetic quote end-to-end | EP-01–03 | CI/IaC/restore/authz/outbox synthetic pass |
| 2. Discover & follow | Search, market session, delayed dashboard, named watchlists | EP-04–05 | Provenance/freshness/outage/optimistic conflict tests |
| 3. Understand | Stock overview, chart, financials, SEC filings, peers, licensed news/events | EP-06–07 | Restatement/correction/document safety/dedup tests |
| 4. Value | Suitable companies receive transparent scenario ranges; others abstain | EP-08 | Finance review, golden/property tests, shadow distribution |
| 5. Portfolio | Manual/CSV ledger, positions, P&L, performance/risk and action processing | EP-09 | Reconciliation, accounting/action properties and disclosure review |
| 6. Monitor | Price/event alerts, in-app/email, quiet/digest, auditable delivery | EP-10 | Alert storm/duplicate/DLQ/unsubscribe/email reputation tests |
| 7. Ask | Filing-grounded Q&A with exact source and numeric tools | EP-11 | Full offline/adversarial/cost thresholds; flag default off until pass |
| 8. Private beta | Reliable, secure, accessible, supportable product | EP-12 | SLO/load/pen test/DR/legal/runbooks/go-live review |

Each slice deploys behind entitlements/flags and is demoable in production-like staging. Do not create horizontal “backend complete” or “UI complete” milestones.

## Epic EP-00 — Product boundary, vendor rights and ADR closure

**Goal/user value:** Ensure the product can legally display and process the data it promises and that engineering has stable decision inputs.

**Likely paths:** `docs/adr/`, `docs/data-dictionary/rights-catalog.*`, `contracts/provider-fixtures/`, `infra/cost/`, `docs/legal/` (access controlled as needed).

**Work**

- Product: freeze controlled instrument universe, target geography, MVP/P1 boundaries, user disclosures and pricing hypotheses.
- Data/procurement: RFP market/reference, fundamentals, news/events and optional transcripts; execute sample bake-off and normalized cost model.
- Legal/security: data-use checklist, AI/DPA, advisory boundary, privacy/email/India-U.S. review.
- Architecture: decide build/package managers, identity, time-series baseline, queue, provider selection, contract formats, deployment region/account topology.

**Dependencies:** Human owners/vendor engagement only.  
**Acceptance:** Go/no-go items 1–5 resolved; signed/conditional rights catalog covers display, cache, derived, alerts, AI and termination; ADRs 001–010 accepted; P0 budget approved.  
**Tests/evidence:** Provider sample scorecard, contract/right trace review, cost sensitivity, threat-model review.  
**Observability:** Define vendor SLA/limit/cost metrics before adapter work.  
**Security/compliance:** No production data/key before DPA/contract/security approval.  
**Rollout/rollback:** Decision records include exit clauses and fallback; re-open if terms change.  
**Size:** XL, high uncertainty (commercial/legal); split by provider/data product.

## Epic EP-01 — Repository, delivery platform and operational foundation

**Goal/user value:** A repeatable, secure platform that can ship small slices without endangering user data.

**Likely paths:** `apps/{web,api,worker,ingestion}/`, `modules/`, `contracts/`, `db/migrations/`, `infra/{terraform,docker,observability}/`, `.github/workflows/`, `test/`, root manifests.

**Work**

- Backend: Gradle multi-project Java 21/Spring Boot runtimes; module boundaries; health/readiness; outbox/inbox; RFC 9457 errors.
- Frontend: React/TypeScript strict with Vite and React Router, accessible component shell, TanStack Query, generated typed API client, error/status boundaries.
- Data: PostgreSQL schemas/migration framework, Redis and S3 abstractions; synthetic seed data.
- Infra: local compose, AWS accounts/VPC/ECS/RDS/Redis/S3/SQS/KMS/Secrets/WAF baseline, OTel, CI signed artifacts/SBOM.
- Design: tokens, density/accessibility primitives and provenance/status components.

**Dependencies:** EP-00 baseline ADRs.  
**Acceptance:** One command local start; synthetic provider event reaches UI/SSE with provenance; duplicate event yields one effect; CI and staging IaC; restore and secret rotation drill.  
**Tests:** Module, migration, Testcontainers, outbox crash windows, baseline E2E, accessibility shell, supply-chain scans.  
**Observability:** Trace crosses web/API/event/worker; SLO dashboards deploy with services.  
**Security/compliance:** Least IAM, private network, no production secrets in dev/CI, CSP report-only, log allowlist.  
**Rollout/rollback:** Staging first; canary runtime; expand-contract DB; immutable prior images.  
**Size:** XL, medium uncertainty; split into repo, local/CI, cloud, telemetry workstreams.

## Epic EP-02 — Identity, preferences, entitlements and audit

**Goal/user value:** Users securely control sessions/preferences/data use; paid/licensed data cannot leak.

**Likely paths:** `modules/{identity,preferences,entitlements,audit}/`, `apps/web/app/settings/`, `contracts/openapi/identity.yaml`, `db/migrations/iam_*`, `test/security/authorization/`.

**Work**

- Backend: OIDC/session rotation/revoke, consent, preferences, RBAC+ABAC, entitlement/usage service, append-only audit, export/delete job skeleton.
- Frontend: sign-in/callback, session/security/preferences/plan usage, consent and data-control flows.
- Data: IAM/entitlement/audit schemas, purge/deletion ledger, rights catalog loader.
- Infra: IdP, SES verification/security email, KMS, privileged access/JIT groundwork.
- Design: clear entitlement vs outage states; reauth and destructive confirmation patterns.

**Dependencies:** EP-01; target geography/product boundary.  
**Acceptance:** All owner/plan/use/latency combinations enforce server-side; revocation immediate; session list/revoke; consent/audit/export-delete state.  
**Tests:** Generated authz matrix, session/CSRF/OIDC replay, entitlement cache poisoning/revoke, deletion propagation skeleton.  
**Observability:** Login/session anomalies, authz/entitlement deny reason, privileged/audit integrity.  
**Security/compliance:** Admin MFA/JIT; privacy purpose/retention; no account enumeration.  
**Rollout/rollback:** Internal accounts → beta allowlist; kill premium features on entitlement degradation; no auth downgrade fallback.  
**Size:** L, medium uncertainty (IdP/legal).

## Epic EP-03 — Security master, symbol history and market calendars

**Goal/user value:** Users find the right security across ticker changes and see correct trading-session state.

**Likely paths:** `modules/security-master/`, `contracts/provider-fixtures/reference/`, `db/migrations/reference_*`, `apps/web/components/instrument-search/`, `test/fixtures/calendars/`.

**Work**

- Backend/data: instruments/listings/exchanges/effective symbol mappings, controlled-universe import, search read model, mapping quarantine, versioned calendars/phases.
- Frontend: global search with listing/status/history clarity; market-phase component.
- Infra: scheduled reference/calendar ingest and corrections.
- Design: ambiguous/reused ticker, delisted and market-closed states.

**Dependencies:** EP-00 reference rights, EP-01.  
**Acceptance:** Current/historical ticker resolution; no overlapping mappings; 18-month calendar incl. holidays/early close/DST; unknown mappings quarantine.  
**Tests:** Golden mapping changes/delistings/reuse, calendar property cases, search accessibility/performance.  
**Observability:** Universe completeness, unmapped rate, calendar coverage/corrections.  
**Security/compliance:** Identifier display rights; no provider raw IDs exposed without right.  
**Rollout/rollback:** Shadow compare vendor universe; limited initial exchanges/types; revert mapping version without deleting history.  
**Size:** L, medium uncertainty (data quality).

## Epic EP-04 — Market-data ingestion, snapshots, bars and dashboard

**Goal/user value:** Users discover market state and movements with explicit source, delay and freshness.

**Likely paths:** `modules/market-data/`, `apps/ingestion/providers/market-*`, `apps/web/app/app/page.tsx`, `apps/web/app/app/discover/`, `contracts/events/market/`, `db/migrations/market_*`, `test/load/market-open/`.

**Work**

- Backend: provider REST/WS adapter, cursors/sequence/corrections, quote/bar/action normalization, Redis latest, movers/sector read models, SSE fan-out.
- Frontend: market/session banner, indices, movers, sector heatmap+table, partial/stale status and evidence drawer.
- Data: native partitions, lineage, reconciliation, action versions and adjustment factors.
- Infra: dedicated ingestion tasks, provider egress/secrets, autoscale, circuit/queue/kill switches.
- Design: universe/methodology, delay/entitlement and outage states.

**Dependencies:** EP-00 signed market rights, EP-01–03.  
**Acceptance:** Contracted controlled universe and session coverage; delay labels per datum; stale detected; correction/source switch visible; no per-user upstream sockets.  
**Tests:** Provider golden/contracts, bar/action properties, market-open/fan-out load, disconnect/gap/correction chaos.  
**Observability:** Source→ingest→durable→fan-out freshness, sequence gaps, provider limits/circuit, coverage and cost.  
**Security/compliance:** Entitlement/display/attribution/cache/export rules.  
**Rollout/rollback:** Shadow ingest → internal cohort → delayed beta; disable feed/fan-out independently; serve last-good stale or remove panel.  
**Size:** XL, high uncertainty (provider/entitlements/scale); split ingest, read API, UI.

## Epic EP-05 — Watchlists, saved views and search-to-monitor flow

**Goal/user value:** Users organize companies and monitor relevant quotes/events without losing edits.

**Likely paths:** `modules/watchlists/`, `apps/web/app/app/watchlists/`, `contracts/openapi/watchlists.yaml`, `db/migrations/watchlist_*`, `test/e2e/watchlists.spec.ts`.

**Work:** Watchlist aggregates, limits, version/ETag, add/remove/reorder/bulk resolution, core saved views, audit; virtualized accessible grid, optimistic state and conflict UI; watchlist feeds depend on EP-07 later.  
**Dependencies:** EP-02–04.  
**Acceptance:** Multiple lists, duplicates/limits, atomic/recoverable reorder, bulk error report, saved core columns, cross-user denial, optimistic conflict reconciliation.  
**Tests:** Domain/concurrency/authz, E2E search→add→reorder/import, table virtualization/accessibility.  
**Observability:** Mutation/conflict/limit/error, list sizes/latency without logging holdings.  
**Security/compliance:** Owner scope and entitlement-filtered columns; notes escaped.  
**Rollout/rollback:** Internal → cohorts; server remains authoritative; disable optimistic path if reconciliation defect.  
**Size:** L, low-medium uncertainty.

## Epic EP-06 — Fundamentals, SEC documents and stock workspace

**Goal/user value:** Users inspect traceable financial statements, charts, filings, profiles and deterministic peers.

**Likely paths:** `modules/{fundamentals,documents}/`, `apps/ingestion/providers/sec/`, `apps/worker/document/`, `apps/web/app/app/stocks/[id]/`, `contracts/events/documents/`, `db/migrations/{fundamental,document}_*`, `test/fixtures/sec/`.

**Work**

- Backend/data: polite EDGAR discovery, submissions/XBRL/fetch, immutable objects, sandbox parser, section/chunk/FTS, standardized mapping, restatements, statement APIs, peer method/read model.
- Frontend: persistent ticker header, overview/chart, financial tables/toggles, filing list/viewer, peer reasons and evidence.
- Infra: fetch egress, quarantine/scanner/no-egress parser, S3 lifecycle, parse/index queues.
- Design: units/periods, as-reported vs standardized, correction/partial parse and exact citation navigation.

**Dependencies:** EP-00 fundamentals/document rights, EP-01–04.  
**Acceptance:** Target forms discover/parse/index; exact source/period/unit; amendment history; unsafe/partial document not searchable; peer logic visible; source conflict not overwritten.  
**Tests:** SEC/XBRL/parser goldens, statement equations, malicious documents/SSRF, PIT/restatement and viewer accessibility.  
**Observability:** discovery/fetch/parse/index lag/errors, fact coverage/mapping/conflicts, object lifecycle.  
**Security/compliance:** EDGAR fair access/user agent; copyright/AI rights; sandbox/egress.  
**Rollout/rollback:** Issuer subset → controlled universe; parsing version shadow/reindex; preserve last-good facts/doc versions.  
**Size:** XL, high uncertainty (normalization/parser).

## Epic EP-07 — Licensed news, events and company-impact intelligence

**Goal/user value:** Users see deduplicated relevant news/events and cautious explanations instead of a noisy feed.

**Likely paths:** `modules/news-events/`, `apps/ingestion/providers/news-*`, `apps/worker/nlp/`, `apps/web/app/app/stocks/[id]/{news,events}/`, `contracts/events/news/`, `db/migrations/news_*`, `test/evaluation/news/`.

**Work:** Licensed ingest/cursors/takedowns, canonicalization/clustering, entity linking, event extraction, tone and likely-impact separation, ticker/watchlist/calendar APIs, evidence UI. Python service only if evaluation proves required; otherwise approved managed/JVM/batch approach.  
**Dependencies:** EP-00 news rights, EP-03, EP-06 entities/documents, EP-01 queues/model gateway.  
**Acceptance:** Dedup/entity/event/sentiment meet labeled thresholds; source/timing/evidence/confidence visible; takedown cascades; article still viewable without inference if NLP fails.  
**Tests:** Golden/contract, duplicate/entity labeled eval, model calibration/evidence, deletion, burst/load, injection/sanitization.  
**Observability:** provider/publication lag, clusters, entity confidence, model/calibration drift, takedown SLA, cost.  
**Security/compliance:** publisher/AI/snippet rights, untrusted HTML, no causal claim.  
**Rollout/rollback:** Raw licensed feed → cluster → entity → events → sentiment flags independently; roll back model version, never hide source.  
**Size:** XL, high uncertainty (rights/model quality).

## Epic EP-08 — Deterministic valuation and user scenarios

**Goal/user value:** Users can test transparent bear/base/bull values and understand exactly which assumptions drive them.

**Likely paths:** `modules/valuation/`, `apps/web/app/app/stocks/[id]/valuation/`, `contracts/openapi/valuation.yaml`, `db/migrations/valuation_*`, `test/golden/valuation/`, `docs/model-cards/valuation/`.

**Work:** Applicability engine; FCFF/reverse DCF/comps/historical bands/DDM; bank/insurer residual income, REIT NAV/AFFO and pre-profit scenarios or abstention; scenario/sensitivity/disagreement service; assumption/evidence UI.  
**Dependencies:** EP-03–06; approved model governance.  
**Acceptance:** Immutable reproducible runs, typed inputs/source periods, coherent scenarios, range/sensitivity/disagreement, sector applicability/abstention, no LLM calculation/advice language.  
**Tests:** Independent goldens/property/metamorphic, units/currency/splits/restatement, root solver and invalid cells, authorization for custom scenarios.  
**Observability:** applicability/abstention, compute latency/cache, input staleness/conflict, model version output shifts.  
**Security/compliance:** counsel copy review; finance owner; overrides scoped; no hidden consensus blend.  
**Rollout/rollback:** Shadow representative universe → finance/internal → beta; default model pointer rollback; immutable old runs remain labeled.  
**Size:** XL, medium-high uncertainty (model/data governance); split per model family.

## Epic EP-09 — Portfolio ledger, CSV import and analytics

**Goal/user value:** Users can reconcile external holdings and understand performance/risk without claiming broker or tax equivalence.

**Likely paths:** `modules/portfolio/`, `apps/web/app/app/portfolios/`, `apps/worker/portfolio/`, `contracts/events/portfolio/`, `db/migrations/portfolio_*`, `test/fixtures/portfolio-import/`.

**Work**

- Backend: immutable ledger, cash/security effects, lots, corrections, import state machine/idempotency, actions replay/exceptions, positions, TWR/XIRR, P&L/income/fees, benchmark/FX, exposure/risk.
- Frontend/design: manual entry, full-screen mapping/validation/preview/reconcile, portfolio tabs and estimate/disclosure states.
- Data/infra: encrypted short-lived raw uploads, async jobs, valuation read models and scheduled reconciliation.

**Dependencies:** EP-02–06; corporate actions/FX; accounting policy approval.  
**Acceptance:** Import errors never partially commit; duplicate retry safe; ledger/lots reconcile; actions replay; USD/native/INR effects explicit; methodology/disclosures adjacent.  
**Tests:** Accounting/action properties, CSV fuzz/goldens, XIRR/TWR independent reference, concurrent commit, cross-user/upload security, revaluation/load.  
**Observability:** import stage/error/reconcile, action exceptions, valuation coverage/lag, computation version and queue age.  
**Security/compliance:** sensitive financial data, CSV formula/malware, tax/advice boundary, short raw retention.  
**Rollout/rollback:** Manual-only internal → CSV dry-run → commit beta → analytics; ledger version immutable; disable new imports while reads remain.  
**Size:** XL, high uncertainty (accounting/action/format breadth); split ledger, import, actions, analytics.

## Epic EP-10 — Alert evaluation, in-app and email delivery

**Goal/user value:** Users are notified once, at the expected cadence, with the evidence and data delay that triggered the condition.

**Likely paths:** `modules/alerts/`, `apps/worker/{alert,delivery}/`, `apps/web/app/app/{alerts,notifications}/`, `contracts/events/alerts/`, `db/migrations/alert_*`, `infra/terraform/ses/`, `test/load/alert-storm/`.

**Work:** Typed rule schemas/index, event-time evaluator/state, cooldown/quiet/digest, intent/effect idempotency, in-app/SSE, SES templates/subscription/suppression, attempts/retry/DLQ/audit, rule history/test preview. Start price %, filing, earnings and news events.  
**Dependencies:** EP-02, EP-04, EP-07; EP-08/09 for later rule types.  
**Acceptance:** One business effect under duplicate/reorder/replay; delayed data preview; quiet/digest/time zone; unsubscribe/preferences; visible terminal failure/audit; correction behavior.  
**Tests:** Predicate properties/virtual clock, E2E, SES simulator/signature, duplicate/reorder/correction, storm/soak/DLQ/redrive/unsubscribe.  
**Observability:** evaluation/delivery latency, suppressed/duplicate, queue/DLQ, bounce/complaint and per-user/channel caps.  
**Security/compliance:** verified destination, email law/copy, signed unsubscribe, template injection, abuse controls.  
**Rollout/rollback:** In-app internal → email internal → beta cohorts; separate channel/evaluator kill switches; pause rules without deleting history.  
**Size:** XL, medium uncertainty.

## Epic EP-11 — Stock-scoped cited research assistant

**Goal/user value:** Users ask filing questions and receive exact, temporally correct facts/calculations with source opening.

**Likely paths:** `modules/ai-research/`, `apps/api/ai-gateway/`, `apps/worker/embeddings/`, `apps/web/app/app/research/`, `contracts/openapi/research.yaml`, `db/migrations/research_*`, `test/evaluation/rag/`, `docs/model-cards/rag/`.

**Work:** Corpus rights/index, hybrid retrieval, typed tools/auth, point-in-time planner, LLM policy gateway, structured answer/claim/citation validator, conversation retention, exact viewer anchors, evaluation harness/cost meter.  
**Dependencies:** EP-00 AI/data rights; EP-02, EP-06; EP-08 for valuation tools; EP-07 optional news.  
**Acceptance:** Offline thresholds in AI plan, exact citation open, numeric tools, no post-cutoff evidence, scope auth every tool, missing/conflicting/unlicensed refusal, cost cap/cancel.  
**Tests:** Frozen eval/adversarial injection/exfiltration, cross-user/entitlement, malformed model stub, retrieval/temporal/citation, load/cost/cancel/deletion.  
**Observability:** latency/tokens/cost/tool/retrieval/validator/refusal, corpus/version/rights and quality canaries without prompt-body logging.  
**Security/compliance:** DPA/no training, data minimization, no arbitrary web/tool/action, content retention and advisory refusal.  
**Rollout/rollback:** Offline → shadow → staff → selected tickers/beta; flag off by default; pin model; disable generation while documents/tools remain.  
**Size:** XL, high uncertainty (rights/quality/cost).

## Epic EP-12 — Reliability, accessibility, security and private beta

**Goal/user value:** The integrated product remains trustworthy under market bursts, failures and real user behavior.

**Likely paths:** `test/{e2e,load,chaos,security,evaluation}/`, `infra/observability/`, `infra/runbooks/`, `docs/runbooks/`, all apps/modules for fixes.

**Work:** SLO/error budgets, capacity/soak/chaos, WCAG manual audit, pen test/remediation, DR/restore/deletion drills, operational/admin data health, support playbooks, cost budgets, correction communications and beta instrumentation.  
**Dependencies:** All P0 feature epics.  
**Acceptance:** Private-beta success criteria from executive plan; zero critical auth/entitlement/injection issues; RPO/RTO drill; legal/data/model approvals; on-call ownership.  
**Tests:** Full section 12 matrix.  
**Observability:** All dashboards/pages/runbooks; synthetic critical journeys.  
**Security/compliance:** Pen test, privacy workflow, access review, incident tabletop, provider/user terms.  
**Rollout/rollback:** Staff → 1% invited → 10% → bounded beta, with automated SLO/data/cost rollback and user-visible incident process.  
**Size:** XL, medium uncertainty; continuous program, with finite beta gate.

## Epic EP-13 — INDmoney U.S. account feasibility spike

**Goal/user value:** Determine whether an official safe read-only connection exists without committing the MVP to it.

**Likely paths:** `docs/spikes/indmoney-us-integration.md`, `contracts/provider-fixtures/indmoney-approved/` only if vendor supplies sandbox; no production connector code in spike unless separately approved.

**Work:** Vendor/commercial/legal questions in provider plan; exact account/API/OAuth/data rights/security/sandbox; map holdings/transactions/actions/cash IDs to portfolio; prototype only with vendor sandbox and non-sensitive tokens.  
**Dependencies:** EP-00 and vendor response; not on MVP critical path.  
**Acceptance:** Written provider confirmation, sandbox trace, consent/revocation/token/storage DFD, data-field/reconciliation/limits/SLA/price and decision among OAuth, CSV, manual.  
**Tests:** Sandbox contract and reconciliation only if approved.  
**Observability/security/compliance:** Token lifecycle/audit/rate/revoke design; no credentials/MPIN/TOTP/password/order scopes.  
**Rollout/rollback:** Spike conclusion only; production is a new P2 ADR/epic.  
**Size:** M engineering, high external uncertainty.

## Epic EP-14 — P1 licensed and advanced research features

**Goal/user value:** Add estimates/analyst/ownership/insiders/transcripts, advanced screens/charts/factors/push only after core reliability and economics prove value.

**Likely paths:** Corresponding existing modules plus new provider adapters/entitlements; no default new microservice.

**Dependencies:** Private beta metrics, dataset-specific rights/budget and P0 contexts.  
**Acceptance/tests/observability/security:** Each data product repeats EP-00 rights gate, lineage/PIT/quality/adapters, UX provenance, contract/load/security and flag rollout.  
**Rollout/rollback:** Dataset and surface flags independently; source-removal/takedown path proven.  
**Size:** XL program, high uncertainty; split by data product/feature. Social/prediction is not part of this epic without a separate experimental approval.

## Team topology

Recommended minimum topology for parallel execution after Slice 1:

| Team/capability | Core skills/ownership |
|---|---|
| Platform & security (3–4) | Java/Spring, AWS/IaC, identity/authz, CI/CD, OTel, incident/DR, supply chain |
| Market/data platform (3–4) | Streaming/polling, PostgreSQL/time series, provider contracts, security master, data quality/reconciliation |
| Research experience (3–4) | React/TypeScript/Vite, accessible dense data UI, charts/tables, API integration, performance |
| Financial domain (3–4) | Valuation, accounting, corporate actions, portfolio performance/risk, Java/data engineering |
| Intelligence (2–3) | IR/RAG, NLP/evaluation, document parsing, model governance; Python only when justified |
| Product/design (2) | Fintech product lead and product designer/researcher with WCAG/data visualization depth |
| Shared specialists | Data licensing/procurement, U.S./India counsel/compliance, security engineer, SRE, QA automation, finance/model-risk reviewer |

For a smaller team, preserve dependency order and reduce concurrent scope; do not assign one person simultaneous responsibility for provider ingestion, valuation correctness, portfolio accounting, RAG and security. Contexts have named code/data/SLO owners. Temporary “platform” ownership does not become a ticket queue; paved roads and embedded reviews are preferred.

## Operating-cost model

### Assumptions

| Variable | Pilot | Growth | Scale |
|---|---:|---:|---:|
| MAU / DAU | 1k / 100 | 25k / 3k | 250k / 30k |
| Peak concurrent web users | 100 | 2,000 | 20,000 |
| Concurrent subscribed symbols (deduped upstream) | 500 | 5,000 | 10,000+ controlled/full universe |
| Monthly API requests | 3m | 100m | 1.2b |
| New/updated docs monthly | 5k | 50k | 300k |
| RAG answers monthly | 10k | 250k | 3m |
| Email deliveries monthly | 25k | 750k | 10m |
| Quote storage | snapshots/minute bars, no full ticks | same with partitions/lifecycle | same unless separately approved |

### Monthly planning envelope (USD)

| Cost bucket | Pilot | Growth | Scale | Main assumptions/driver |
|---|---:|---:|---:|---|
| Compute/load balancers/CDN/egress | $500–$1.5k | $3k–$10k | $20k–$65k | ECS tasks, SSE connections, bandwidth, NAT; savings plans after stable |
| PostgreSQL/Redis/search | $600–$1.5k | $3k–$9k | $15k–$45k | Multi-AZ, IOPS/storage/replicas, Redis nodes; OpenSearch excluded |
| S3/queues/telemetry/security | $400–$1k | $2k–$6k | $10k–$30k | logs/traces can dominate if uncontrolled; SQS generally minor |
| Data licenses/entitlements | $2.5k–$20k+ | $15k–$100k+ | $75k–$500k+ | customer display, exchange, news, fundamentals, users; biggest unknown |
| LLM/embeddings/reranking | $0.5k–$2k | $8k–$35k | $70k–$350k | model mix, prompt/corpus, answers, cache and plan caps |
| Email | <$100 | $100–$500 | $1k–$3k | SES plan/volume/data; current public pricing must be rechecked at launch |
| **Total** | **$4.5k–$26k+** | **$31k–$161k+** | **$191k–$993k+** | Excludes staff, legal, tax, support, payment fees and one-time migration |

These ranges are illustrative 2026 planning values, not quotes. Amazon publicly describes SQS pay-per-request with a free request allowance and SES volume-based pricing, but region/account/current plan must be modeled at procurement. [SQS pricing](https://aws.amazon.com/sqs/pricing/), [SES pricing](https://aws.amazon.com/ses/pricing/)

### Cost controls and sensitivities

- **Market/news licenses** dominate fixed cost and may include per-user/exchange fees. Negotiate controlled-universe/delayed/history bundles and termination/derived-data rights.
- **AI:** route exact questions to tools/smaller approved model, cap retrieval/context/output, semantic cache only identical authorized scope/corpus/cutoff, plan quotas, daily budget kill switch.
- **Telemetry:** sample ordinary successful traces, retain aggregates, never sample critical audit/errors; high-cardinality/log-body avoidance.
- **Data:** no full ticks/article bodies without need/right; partition/compress/lifecycle; re-embed only changed chunks.
- **Network:** VPC endpoints, avoid unnecessary NAT and repeated object/provider transfers.
- **Capacity:** deduplicate upstream symbol subscriptions across users; SSE coalescing; batch queue/provider requests where allowed.

Finance should rerun model using signed quotes and sensitivity at 10%, 50% and 100% AI-feature adoption, real-time entitlement uptake and document retention.

## P0 traceability matrix

The matrix maps every P0 requirement to implementation and proof. `AC` references the requirement’s acceptance plus the named test evidence; rollout always uses entitlement/feature flag and audit unless stated.

| Requirement | Context/component | API/event + schema | Acceptance/test evidence | Rollout/rollback |
|---|---|---|---|---|
| PRV-001 | Provenance UI components, all data contexts | Common provenance; source tables | E2E user identifies source/class/delay; accessibility comprehension | Component flag; never omit on fallback |
| PRV-002 | API/common contracts | Provenance ref/envelope | OpenAPI contract and client resolution | Additive contract; reject missing in CI |
| PRV-003 | All ingest/derived contexts | correction/restatement events; version intervals | late correction/replay tests, audit chain | version pointer rollback |
| PRV-004 | Fundamentals/market/news | conflict quality state; fact/source versions | disagreement fixture stays source-separated | precedence config version rollback |
| PRV-005 | Entitlements + market UI | latency class and rights catalog | plan/source cache/auth matrix; no real-time mislabeled | fail closed/remove data |
| FR-ID-001 | Identity | `/me`, sessions; `iam.*` | OIDC/session rotation/revoke/CSRF/replay | beta allowlist; no insecure fallback |
| FR-ID-002 | Preferences/privacy | `/me/preferences`, export/delete; preference/consent | time zone/quiet/export/delete E2E | config/processing-purpose flags |
| FR-ID-003 | Entitlements | `/me/entitlements`; entitlement/usage tables/events | generated feature/data/use matrix | revoke push; fail closed |
| FR-ID-004 | Audit | admin/user mutations; `ops.audit_logs` | required-event audit completeness/integrity | sensitive command fails if mandatory audit unavailable |
| FR-DIS-001 | Security master/search | `/instruments/search`; instrument/listing/mapping | current/history/reused/delisted fixtures | controlled universe/version |
| FR-DIS-002 | Calendars | `/market/session`; trading sessions | DST/holiday/early close properties | calendar version rollback |
| FR-DIS-003 | Market/dashboard | indices/movers/sectors/calendar/news APIs; market/news tables | dashboard partial-state E2E and load | panel/data-product flags |
| FR-DIS-004 | Movers/methodology | `/market/movers`; read model/version | universe/formula/filter/cutoff visible; microcap fixture | methodology version switch |
| FR-WL-001 | Watchlists | watchlist/items/import APIs/tables | add/remove/reorder/bulk/duplicate/limit E2E | cohort flag, server source of truth |
| FR-WL-002 | Saved views | `/watchlists/{id}?viewId`; `saved_views` | validated core columns and persistent accessible view | disable unsupported column |
| FR-WL-003 | Watchlist feed | stock/news/event/document APIs; entity links | owner/entitlement/relevance and outage partial test | feed source flags |
| FR-WL-004 | Watchlist concurrency/audit | ETag/If-Match/reorder; audit table | concurrent optimistic conflict/reapply test | disable optimistic UI |
| FR-STK-001 | Stock overview | instrument/snapshot/bars/news/events/peers | responsive/accessibility/provenance E2E | tab/panel flags |
| FR-STK-002 | Fundamentals | `/financials`; period/statement/fact versions | annual/quarter/TTM, representation, restatement goldens | mapping/version rollback |
| FR-STK-003 | Chart/market/actions | `/bars`; bars/actions | action markers, adjusted/raw, gaps/session tests | layer flags; last-good |
| FR-STK-004 | News intelligence | `/news`; cluster/link/sentiment/event | dedup/entity/tone-impact labeled thresholds | model/source flags independently |
| FR-STK-005 | Events | `/events`, `/calendar`; extracted/structured events | confirmed vs estimated, corrections, scope E2E | event-type/source flags |
| FR-STK-006 | Documents | `/documents`, section; doc/version/section/chunk | form coverage, safe parser, exact source/version | issuer/form rollout; deindex unsafe |
| FR-STK-007 | Peers | `/peers`; peer memberships | reason/exclusion/data completeness and user edit test | method version rollback |
| VAL-001 | Valuation | run APIs/events; model/run/scenario tables | independent golden/property for four model families | model version pointer |
| VAL-002 | Applicability | applicability/run `422`; model rules | bank/insurer/REIT/pre-profit eligible/abstain fixtures | hard block unaffected by UI flag |
| VAL-003 | Scenarios/UI | valuation run response; scenarios/sensitivity | range/sensitivity/recency/disagreement visible | revert model/UI together |
| VAL-004 | Calculation engine | run/input/derivation lineage | units/currency/shares/net-debt/precision properties | immutable prior run; rollback default |
| VAL-005 | Alerts + scenarios | alert predicate on user/model condition | neutral language, user origin, delayed preview | rule type flag/pause |
| FR-NEWS-001 | News ingestion | clustered event; articles/clusters/members | URL/syndication/correction/delete goldens | provider/cluster flag |
| FR-NEWS-002 | Entity resolver | entity links/events | ambiguous ticker precision threshold/evidence | threshold/model rollback |
| FR-NEWS-003 | Event classifier | event-extracted; extracted_events | taxonomy labeled evaluation | per-event-type display flag |
| FR-NEWS-004 | Sentiment | sentiment-updated; assessments | separate tasks, calibration/evidence thresholds | hide inference, keep source article |
| FR-ALT-001 | Alert predicates | alert CRUD/evaluate; rules/state/evaluations | price/%/earnings/filing/news predicate and event tests | each rule type flag |
| FR-ALT-002 | Preferences/delivery | notification prefs/intents/deliveries | quiet/time zone/cooldown/digest/channel E2E | channel/mode flags |
| FR-ALT-003 | Idempotent workflow | alert-triggered/delivery events; attempts/effects | duplicate/reorder/retry/DLQ storm test | pause evaluator/channel; redrive controlled |
| FR-ALT-004 | Email compliance | signed unsubscribe; preferences/suppression | unsubscribe replay/expiry and suppression/complaint test | disable marketing/alert email independently |
| FR-PORT-001 | Portfolio ledger | transaction/correction APIs; transactions/entries | balance, immutable correction, owner tests | disable write, preserve read/export |
| FR-PORT-002 | CSV import | import state APIs/events; jobs/rows/reconcile | fuzz/mapping/preview/no partial/double commit E2E | dry-run first; disable commit |
| FR-PORT-003 | Analytics | positions/performance/risk APIs/tables | independent TWR/XIRR/P&L/risk goldens and coverage | metric-level flags/version rollback |
| FR-PORT-004 | Corporate actions | action-applied event; action/generated tx/lots | split/dividend/merger/spinoff/replay/correction properties | exception/pause action type |
| FR-PORT-005 | Currency/FX | positions/performance; FX refs/valuations | native/USD/INR and FX decomposition fixtures | omit INR if stale/unlicensed |
| FR-PORT-006 | Boundary/copy | portfolio UI/API limitations | disclosure visible; copy/counsel/accessibility review | global boundary banner flag cannot be hidden by user |
| AI-001 | RAG/retrieval | conversation/message; doc search/citations | exact citation/open, rights/scope tests | default-off model/corpus flag |
| AI-002 | Structured tools | tool calls + financial/valuation APIs | numeric exactness/tool-use and no prose calculation set | disable failing tool/question class |
| AI-003 | Claim typing | cited claims/tool calls | claim-type/citation completeness validator | no answer if validator fails |
| AI-004 | PIT planner | conversation cutoff; fact/doc available intervals | temporal eval ≥99%, future sentinel zero leak | pin prior retriever/model |
| AI-005 | Abstention | refused answer event/status | missing/stale/conflict/unlicensed eval | qualify/refuse, no general-model fallback |
| AI-006 | Injection defenses | AI gateway/tool auth/rights | critical adversarial suite zero breach | immediate AI kill switch |
| NFR-001 | Platform/SRE | SLO metrics and dashboards | SLO burn/chaos acceptance | error-budget release freeze |
| NFR-002 | Web/design | all routes/components | WCAG automated + manual keyboard/screen-reader/zoom | block release on critical issue |
| NFR-003 | Web responsive | route layouts | 360/768/1280/1600 journey tests | feature route flag |
| NFR-004 | Tables/query | virtualization/keyset APIs | representative 10k-row performance/a11y | cap rows/columns/load shed |
| NFR-005 | Security/infra | KMS/TLS/authz | threat/security release criteria | revoke/rotate/isolate |
| NFR-006 | Test platform | mocks/fixtures/clock | CI with network/provider disabled passes | no live dependency waiver |
| NFR-007 | Cost telemetry | usage/provider/AI events | feature/plan attribution without PII | budgets/admission/kill switch |
| NFR-008 | Feature control | `ops.feature_flags` | permission/audit/two-person/kill drill | independent switches |
| NFR-009 | Resilience | backup/restore/queues/circuits | RPO/RTO, provider/Redis/queue chaos | DR/last-good/load shedding |

## Definition of done for every epic

- Requirement/ADR and threat-model links, domain/API/event/schema/data-rights change documented.
- Acceptance and negative/failure states implemented and automated at appropriate test levels.
- Source/as-of/classification, authorization/entitlement, idempotency/concurrency and audit verified.
- Dashboards/alerts/runbook, cost attribution and capacity impact exist before broad rollout.
- Accessibility/design/copy, security/privacy and domain owner reviews complete.
- Feature flag/cohort, migration/backfill, rollback/data correction and support communication tested.
- No unresolved critical/high security or data-correctness issue; known limitations user-visible.


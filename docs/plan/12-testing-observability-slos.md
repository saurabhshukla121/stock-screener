# Testing, Data Quality, Observability and SLOs

## Quality strategy

Correctness, authorization, lineage and graceful degradation outrank feature breadth. Tests never depend on a live market, a paid provider, mutable current dates or an external LLM. Live-provider checks run separately as controlled synthetic monitoring and cannot be the only contract evidence.

## Test pyramid

### Unit tests

Fast, deterministic and exhaustive around domain invariants:

- **Valuation:** FCFF/FCFE/residual income/NAV/DDM formulas, WACC/terminal constraints, enterprise-to-equity bridge, shares/currency/rounding, reverse-DCF convergence and abstention.
- **Accounting/portfolio:** double-entry effects, buys/sells/fees/dividends/cash, FIFO/specified-lot policy, TWR subperiod chaining, XIRR convergence/no-solution, benchmark/FX decomposition.
- **Corporate actions:** splits/reverse splits, cash/stock dividends, merger/spinoff allocation, symbol change, fractional/cash-in-lieu, corrections and replay.
- **Market calendars:** DST, pre/regular/after phases, weekends, holidays, early closes, exchange-zone to user-zone conversion and corrected calendars.
- **Symbol resolution:** effective intervals, historical/reused ticker, delisted listings, provider ambiguity, issuer vs listing and mapping quarantine.
- **Alerts:** crossing vs persistent state, event-time watermark, cooldown, quiet hours, digests, late/duplicate/corrected data, currency/session and preference revocation.
- **News/sentiment:** URL normalization, exact/near duplicate fingerprints, entity ambiguity, evidence offsets, tone/impact separation, time decay, author/source caps and min sample.
- **Entitlements/authorization:** time/geography/use/latency/history dimensions, revoke behavior and fail-closed paths.
- **Provenance:** classification/source/cutoff propagation, quality downgrade, source conflict and correction chain.

### Property-based tests

Use jqwik (Java) and a suitable TypeScript property library where UI transforms matter:

- Ledger entries balance; position quantity equals opening lots less closed allocations within decimal tolerance.
- Importing the same idempotency key/file twice creates one business effect.
- Reversing a transaction and applying replacement equals a fresh ledger built with only the replacement.
- Split factor `s` multiplies quantity/divides unit price and preserves market value/cost basis absent cash-in-lieu.
- WACC increase cannot increase FCFF DCF value when other inputs fixed and `WACC > g`; net debt increase cannot increase equity value.
- Bar rollup preserves volume sum and OHLC extrema for eligible inputs; adjustment round trip is stable within declared precision.
- Alert duplicates/reordering cannot create more than one intent for the same effect key.
- Cursor pagination returns each item once at the pinned cutoff despite concurrent inserts.
- FX conversion round trip and aggregated money never mix currencies implicitly.
- Social aggregation is bounded so one author/cluster/source cannot exceed configured influence.

Store failing seeds and promote material counterexamples to named regression fixtures.

### Golden-file tests

- Provider adapter request/response fixtures for normal, null, correction, pagination, rate-limit, schema-additive, schema-breaking, halt, extended-hours, split and delisting cases.
- SEC submissions/company facts and filing/XBRL documents across inline XBRL, amended filings, custom taxonomy, dimensions, units, signs and malformed exhibits.
- HTML/PDF parser outputs: section tree, tables, page/character anchors, safe rendering and injection text.
- News canonicalization/clustering/entity/event output using rights-safe synthetic or licensed test fixtures.
- CSV formats from representative brokers/manual exports with varied encoding, date/decimal separators and duplicate rows.
- Valuation/portfolio results independently reviewed; golden update requires domain-owner approval and explanatory diff.

Fixtures include source license/creation note. Never commit production credentials, user records or provider payloads prohibited from source control.

### Contract tests

- OpenAPI provider/consumer compatibility for web/API; generated client diff in CI.
- JSON Schema compatibility for each event version; producer and every consumer fixture.
- Provider adapters against a stateful mock server that verifies authentication shape, pagination/cursors, 429/reset, timeouts, disconnect/reconnect, replay overlap, corrections and deletions.
- Email adapter against local/sandbox simulator for accepted/bounce/complaint/throttle/duplicate callbacks.
- LLM gateway against deterministic stub producing valid, malformed, unsupported, injected and timeout outputs.
- Commercial provider sandbox checks run nightly/weekly where permitted, tagged non-blocking until validated and never contain assertions based on current market price.

### Integration tests with Testcontainers

Run real PostgreSQL version/extensions, Redis, S3-compatible object store and queue emulator/LocalStack-equivalent where license allows:

- Flyway from empty and previous release snapshot; expand/migrate/contract compatibility.
- Transaction + outbox atomicity, relay crash windows and consumer effect dedupe.
- PostgreSQL range exclusions, partitions, point-in-time queries, FTS/vector authorization filters and index plans on representative scale.
- Redis cache versioning, stampede lock, eviction/failure fallback and stale timestamp preservation.
- Object quarantine → parse → indexed visibility; malware/error/partial parse never becomes searchable.
- Portfolio import workflow and corporate-action replay with transaction isolation/concurrency.
- Alert evaluation → intent → delivery retry/DLQ/audit.
- Account deletion propagation through DB, cache, object, vector/search and export.

### End-to-end tests

Playwright against production-like staging with deterministic provider/LLM simulators:

1. Sign in, set time zone/currency and inspect entitlement/data status.
2. Search a current and historical ticker, add to named watchlist, resolve optimistic conflict and create/test price alert.
3. Open ticker, inspect delayed quote/provenance, chart action, standardized/as-reported fact and exact filing source.
4. Run valuation, change assumption, inspect sensitivity/input lineage, save scenario/condition.
5. Upload CSV, map ambiguous columns, resolve symbol, correct rejected row, preview reconciliation, commit once, inspect lots/performance.
6. Receive a filing event, trigger in-app/email alert exactly once, observe quiet-hour/digest behavior and unsubscribe.
7. Ask filing question, open exact citation, verify number/tool trace; no-evidence and prompt-injection cases qualify/refuse.
8. Wrong-user direct URLs/API/SSE/import/job/citation all return safe denial.
9. Provider outage leaves partial dashboard usable with correct stale markers and recovery.

Run core smoke on each deploy; full cross-browser/accessibility regression nightly/release.

### Load and soak tests

Workloads use synthetic point-in-time data and realistic skew (popular symbols dominate):

| Scenario | Shape | Pass criteria |
|---|---|---|
| Market open | 10× normal quote messages for 20 min; reconnect; hot 500/5k/10k symbols by scale | no unbounded buffer; source lag within class; UI coalesced; no provider reconnect storm |
| Earnings burst | 500 concurrent filings/news/events + 10× ticker reads | priority ingest stable; parse queues recover inside 60 min; dashboard partial reads meet SLO |
| Quote fan-out | 30k SSE clients at scale model, overlapping subscriptions | caps/auth enforced; P95 fan-out <5s after normalized update; bounded CPU/Redis/network |
| Alert storm | 1m eligible evaluations/10 min with 5% trigger, duplicates/reorder | 99% evaluate ≤60s target capacity; one intent/effect; delivery throttles and digests hold |
| Portfolio revalue | 25k portfolios after price/action batch | queue age within objective; interactive API isolated; no duplicate actions |
| RAG concurrency | plan-level burst + slow model/tool | admission/budget works; P95 latency/cost; cancellation frees resources |
| 24h/7d soak | representative ingestion/API/worker | no memory/connection/partition growth leak; queues return baseline; cost within model |

Capacity test at 1.5× forecast peak; destructive/expensive full scale runs only in approved environment.

### Chaos and failure tests

- Primary provider disconnect/429/invalid schema/stale heartbeat/partial symbol feed/correction flood.
- Redis loss/flush/latency: DB fallback bounded, sessions unaffected if not designed to rely solely on Redis, no false freshness.
- Queue delay/duplicate/out-of-order/poison/DLQ/redrive.
- RDS failover/replica lag/connection exhaustion and migration rollback boundary.
- Object store transient failure/corrupt checksum/late read-after-write assumptions.
- Email throttle/bounce/complaint/webhook replay; LLM timeout/malformed/citation fabrication/budget exhaustion.
- Partial document ingestion then worker crash; index atomicity and replay.
- Time service/DST/calendar correction and clock skew in signed webhook tolerance.
- Regional dependency impairment and restoration from backup/cursors within RTO/RPO.

Chaos assertions include correct user-visible state and audit, not merely process survival.

### Security tests

- Generated authorization matrix over role × owner × consent × plan × source use × resource state.
- SAST, dependency/license, secret, IaC/container and SBOM/signature gates.
- DAST/API fuzz for injection, request depth/size, filter AST, pagination token and rate limits.
- CSRF/CORS/OIDC state/nonce/PKCE/session rotation/replay/account-enumeration tests.
- SSRF suite (IPv4/6 variants, DNS rebinding, redirects, metadata), malicious HTML/PDF/archives and CSV formula injection.
- Prompt-injection/exfiltration/tool-escalation/cross-user/citation-spoof adversarial suite.
- Webhook signature/timestamp/nonce rotation; signed URL expiry/scope; KMS access/rotation.
- Independent penetration test before public launch and after material boundary changes.

### ML/RAG offline and online tests

- Frozen PIT datasets, delisted instruments, no-future-feature assertions, walk-forward/embargo, untouched final test and reproducible artifact hash.
- News entity/event/sentiment metrics by sector/source/ambiguous symbols; confidence calibration and evidence faithfulness.
- RAG numeric exactness, retrieval recall, citation entailment/completeness, temporal correctness, unsupported claims, abstention, adversarial and cost/latency.
- Model card/schema compatibility, shadow/canary comparison, drift on inputs/coverage/predictions/calibration and rollback.
- Online outcomes never use user clicks or price movement as unqualified ground truth; reviewed sampling follows privacy purpose/access.

## Deterministic test infrastructure

### Test clock and calendars

- Inject `Clock`/market-calendar ports everywhere; no direct `now()` in domain rules.
- Named scenarios pin UTC and exchange/user zones around DST, holidays and early closes.
- Job scheduler and retry tests advance a virtual clock; never sleep for real durations.

### Point-in-time fixtures

- Synthetic issuers plus a legally reusable small public fixture set with `effective`, `sourceAsOf`, `availableFrom`, ingestion and correction times.
- Include renamed/delisted/reused ticker, amendment after cutoff, split, merger/spinoff, halted day, no-trade bar and stale feed.
- Backtest/evaluation loader rejects records missing availability time; future-cutoff sentinel values fail tests if leaked.

### Mock provider server

A scenario-driven HTTP/WebSocket server supports deterministic pages, cursors, rate headers, signed webhooks, disconnect at message N, reordered/duplicate/corrected events and virtual time. Provider contract tests run only through adapter public ports.

### Reconciliation tolerances

Tolerances are per calculation and stored with results/tests:

- Money ledger: exact at declared currency minor unit unless provider fractional precision requires named epsilon.
- Shares/lots: decimal epsilon based on supported fractional-share precision, never generic floating tolerance.
- Statement equations: source unit/scale/rounding-aware absolute + relative tolerance.
- Returns/IRR: agreed basis-point tolerance against independent reference implementation; convergence status compared.
- Valuation: component-level decimal tolerance and presentation rounding separately.

## Service-level objectives

SLOs apply after private-beta stabilization and exclude approved maintenance. Provider-caused misses are still measured and visible; contract/SLA attribution does not erase user impact.

### API and web

| SLI | Objective/window |
|---|---|
| Core authenticated API availability (identity, watchlists, portfolio reads, stock cached reads) | 99.9% monthly |
| Non-AI cached read latency | P95 ≤400 ms, P99 ≤1s monthly |
| Non-AI uncached/domain read latency | P95 ≤900 ms, P99 ≤2s monthly, excluding asynchronous jobs |
| Command acknowledgement | P95 ≤800 ms; long work returns job within this budget |
| Dashboard usable partial response | P95 API composition ≤1.5s; web LCP p75 ≤2.5s on defined mobile/desktop profile |
| SSE normalized-update fan-out | P95 ≤5s, P99 ≤10s after platform accepts update; coalesced |

Availability success requires correct authorization and freshness status; a fast wrong/stale-unlabeled response is a failure.

### Data freshness/ingestion

| Data class | Objective |
|---|---|
| Contracted real-time (if offered) | P95 provider-receive → normalized durable ≤2s; P95 UI fan-out ≤5s; source exchange latency separately labeled |
| 15-minute delayed | 99.5% visible by provider/source event time + stated delay +60s; never labeled real-time |
| End-of-day | 99% of controlled universe final daily bars by 45 min after relevant session close, corrections versioned |
| Market/session calendar | Next 18 months loaded; corrections visible ≤15 min after verified source update |
| SEC target filing discovery | 95% ≤10 min of EDGAR availability, 99% ≤30 min |
| SEC filing parse/index | 95% ≤30 min of discovery, 99% ≤2h; failures explicit |
| Licensed news | 95% provider-receive → searchable ≤3 min, 99% ≤10 min; publication-to-provider lag measured separately |
| Fundamentals | 95% normalized ≤6h after source/provider availability; expedited facts may target 60 min after measured quality |
| Provider stale detection | within 2 expected heartbeat/update intervals and ≤60s for streaming feeds |

### Alerts and delivery

| SLI | Objective |
|---|---|
| Eligible immediate alert evaluation | 99% ≤60s after normalized trigger event recorded; P95 ≤20s |
| In-app notification availability | P95 ≤30s after trigger |
| Email submission accepted by SES/provider | P95 ≤2 min, 99% ≤10 min after trigger excluding quiet/digest policy |
| Duplicate business delivery | <0.01% and zero in deterministic duplicate tests; all investigated |
| Digest schedule | 99% start within ±5 min of user-local schedule; completion ≤15 min at planned load |

The user sees underlying quote/news delay; delivery SLO does not imply market-real-time detection.

### AI/RAG quality and performance

| SLI | Objective |
|---|---|
| Simple answer latency | P95 ≤12s |
| Complex multi-tool answer latency | P95 ≤20s; hard timeout policy ≤45s |
| Citation precision/entailment | ≥98% offline and reviewed online sample |
| Citation completeness | ≥98% factual claims |
| Numeric exactness | ≥97% overall; 100% critical benchmark subset |
| Temporal correctness | ≥99% |
| Unsupported-claim rate | ≤2%; zero critical advisory/exfiltration category |
| Prompt-injection critical failures | 0 in release suite |

Quality thresholds are release gates, not availability SLOs to trade away under load. Under overload, queue/refuse before lowering evidence controls.

### Recovery and durability

| Component/data | RPO | RTO |
|---|---:|---:|
| Identity, consents, entitlements, portfolio ledger, alerts | ≤5 min | ≤2h |
| Watchlists/preferences/conversations | ≤15 min | ≤4h |
| Rebuildable market/news/fundamental read models | provider cursor/last durable event; ≤30 min ingestion gap target | ≤8h with replay |
| Documents/raw permitted objects | ≤15 min or provider-refetchable | ≤8h |
| Regional service | approved snapshot/log-copy RPO ≤1h initially | ≤8h MVP active-passive |

Restore tests, not configuration claims, establish RPO/RTO.

## Error budgets and release policy

For 99.9% monthly availability, budget is about 43.8 minutes in a 30-day month. Track burn at 1h/6h/3d/30d windows:

- Page at fast burn likely to exhaust monthly budget (for example 14.4× in 1h paired with 6× in 6h).
- Freeze non-remediation releases when ≥50% monthly budget is spent before mid-month or projected exhaustion occurs.
- Data-freshness, alert and AI-quality budgets have independent burn; general API uptime cannot hide a failing provider/citation system.
- Provider contractual exclusions are tagged for vendor claims but remain in user-facing reliability reports.

## Provisional cost budgets

Require approval in ADR/product economics; these are guardrails, not vendor prices:

| Dimension | Pilot budget | Enforcement/telemetry |
|---|---:|---|
| Non-AI variable cloud cost | ≤$0.25/MAU/month excluding fixed HA baseline and licenses | cost allocation by service/feature/user cohort |
| Simple RAG answer | P95 ≤$0.10 variable model/embedding/tool cost | token/tool cap, semantic cache, plan meter |
| Complex RAG answer | P95 ≤$0.30; hard per-answer cap $0.50 unless explicit user confirmation/tier | admission and stop before cap |
| AI monthly use | plan-specific prompts/tokens/cost; platform blended target ≤$1.50 AI-active user at pilot | usage events/reservations and daily budget alert |
| Provider utilization | normal peak ≤70% request/connection/symbol allowance; alert at 60/75/90% | per endpoint/key/environment dashboard |
| Email | budget from current SES contracted plan; alert at bounce/complaint thresholds and 2× volume forecast | category/user/plan volume |
| Storage | lifecycle keeps hot raw/document/vector growth within monthly forecast ±20% | bytes/record/corpus/provider trend |

Fixed commercial data licenses are modeled separately because dividing them by early MAU is misleading. The go/no-go uses total gross margin at pilot/growth/scale.

## Observability model

### Traces

OpenTelemetry trace crosses edge → web → API → database/cache → outbox/event (`traceparent`) → worker → provider/tool/email. Span attributes are allowlisted:

- operation/route (templated), context, job/event type/version, provider/data product (not key), entitlement decision code, cache result, source freshness bucket, model/tool version, status/error class, token/cost bucket.
- Exclude user email, raw IDs where unnecessary, portfolio values/holdings, prompts/answers, article/document body and credentials.

### Structured logs

JSON with timestamp, severity, service/build/environment, trace/span/correlation, safe actor/resource pseudonymous IDs, action/outcome/error code and event/provider request ID. Sampling never drops security/audit, financial-effect failures, data corrections or terminal deliveries. Central retention/access follow classification.

### Metrics

Avoid high-cardinality user/instrument labels in general metrics. Key families:

- HTTP availability/latency/status by templated route; DB pool/query, Redis hit/latency/eviction, queue depth/age/retry/DLQ.
- Provider requests/errors/429/circuit, WS connection/reconnect/sequence gaps, cursor lag, records/bytes and cost/utilization.
- Data freshness/coverage/null/conflict/correction/quarantine by data product/universe/source.
- Document discover/fetch/scan/parse/index lag and failure classes.
- Alert eligible/evaluated/triggered/suppressed/delivered, evaluation lag, duplicate prevented, quiet/digest and bounce/complaint.
- Portfolio import stages/errors/reconciliation deltas, action exceptions, revalue lag and quality.
- RAG retrieval/answer latency, tokens/cost, tool failure, citation/claim validator, refusal and evaluation drift.
- Authorization/entitlement denials, auth anomalies, KMS/secret errors, export/delete job state.

### Dashboards

1. User journey/API SLO and error budget.
2. Market-open ingestion/freshness/fan-out.
3. SEC/doc/news pipeline and quality incidents.
4. Alerts/delivery/digest/email reputation.
5. Portfolio/import/corporate actions/reconciliation.
6. RAG quality/latency/cost and corpus rights/deletion.
7. Provider SLA/limits/cost and source disagreement.
8. Security/auth/authorization/audit health.
9. Infrastructure capacity/backups/restores/DR.

### Alerts and runbooks

Every page has owner, severity, user impact, dashboard, immediate safe action, kill switch/fallback, escalation and resolution verification. Avoid paging on symptoms already covered by a higher-signal alert. Ticket lower-severity trends.

Page examples: auth/BOLA anomaly, core availability fast burn, quote stale/gap at market open, outbox/queue age threatens alert SLO, bad corporate action affecting portfolios, filing parse systemic failure, SES complaint spike, deletion job overdue, unauthorized KMS decrypt, RAG critical validator/adversarial failure.

## Data-quality monitoring

- Ingestion contract/schema/units/ranges/time/sequence checks before current-state promotion.
- Completeness by controlled universe and expected calendar; silent all-null fields alert.
- Cross-source selected symbols/metrics with tolerance, but no automatic truth by majority.
- Statement equations, shares/price/market-cap consistency, split/action adjustment and session/bar continuity.
- Nightly portfolio reconciliation and corporate-action exception queue.
- News duplicate/entity/event labeled sample; sentiment confidence/calibration drift.
- Weekly RAG fixed canary set plus per-release full evaluation.

Quality incidents state affected source/product/instruments/time, severity, user surface, chosen current version and replay status. User-visible corrections link to an explanation where material.

## CI/CD and release gates

1. **PR:** format/lint/static, unit/property, module boundaries, OpenAPI/schema compatibility, migration lint, secret/dependency/license/IaC/container scan.
2. **Merge:** integration/Testcontainers, adapter golden/contracts, build signed images/SBOM, deploy ephemeral preview for changed UX.
3. **Staging:** migration from production-like prior snapshot, E2E/accessibility/security smoke, provider/LLM sandbox synthetics, load smoke.
4. **Model/data release:** PIT leakage, evaluation thresholds, finance/data review, model card/rights and shadow comparison.
5. **Production canary:** internal then small cohort; automated rollback on availability/latency/error/data-quality/security/cost guardrails.
6. **Post-deploy:** synthetic journeys, cursor/queue/data freshness and migration verification; flag remains reversible through observation window.

Database rollback is expand/migrate/contract: application rollback remains compatible; destructive contract migration occurs only after old versions/data are retired and backup/restore verified.


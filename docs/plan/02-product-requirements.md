# Product Requirements

## Product definition

A self-directed U.S.-equities research application built around:

1. **Discover:** find instruments, market moves, themes, events, and research candidates.
2. **Understand:** inspect reported facts, calculations, valuation scenarios, documents, news, risks, catalysts, and peers.
3. **Monitor:** follow watchlists and manually/imported portfolios; receive auditable alerts explaining material changes.

The product is not a broker, registered investment adviser, tax engine, or autonomous trading system. It does not execute orders, select securities for a user, or express personalized buy/sell/hold instructions.

## Users and jobs

| Persona | Primary job | Important boundary |
|---|---|---|
| Self-directed long-term investor | Build and monitor a research thesis across filings, fundamentals and valuation | Wants interpretation, but must retain the decision |
| Active research user | Triage moves/events quickly across many tickers | Needs freshness/entitlement clarity and dense views |
| India-based U.S. investor | Understand USD assets in USD and INR and reconcile external holdings | Tax/currency output is informational, not filing advice |
| Research operations/admin | Monitor ingestion, corrections, provider health, model versions and audit | Requires privileged, separately authorized tools |
| Compliance/support | Investigate consent, entitlement, notification and cited-output history | Read access must be scoped and audited |

## Mandatory data presentation contract

### `DataProvenance`

Every datum implements this logical contract:

| Field | Meaning |
|---|---|
| `classification` | `REPORTED`, `PROVIDER_SUPPLIED`, `CALCULATED`, `ESTIMATED`, `AI_GENERATED` |
| `sourceProvider` / `sourceId` | Contracted provider and immutable provider/source record ID |
| `sourceUrl` | Licensed/canonical source URL when display is permitted |
| `sourceAsOf` | Provider timestamp or filing/publication time |
| `effectivePeriod` | Fiscal/event/bar interval to which the datum applies |
| `ingestedAt` / `computedAt` | Platform processing timestamps |
| `availableFrom` / `availableTo` | Point-in-time knowledge interval, when applicable |
| `latencyClass` | `REAL_TIME`, `DELAYED_15M`, `END_OF_DAY`, `PERIODIC`, `UNKNOWN` |
| `qualityState` | `FRESH`, `STALE`, `PARTIAL`, `CONFLICTED`, `CORRECTED`, `UNAVAILABLE` |
| `transformVersion` / `modelVersion` | Reproducible processing version |
| `assumptions` | Named, versioned inputs/defaults |
| `confidence` / `limitations` | Calibrated score/band and human-readable limitations |
| `attribution` | Provider/exchange attribution required by contract |

**PRV-001:** The UI displays classification, source, as-of, latency, and quality state adjacent to the value or section—not solely in a tooltip.  
**PRV-002:** API responses include provenance objects or stable provenance references.  
**PRV-003:** Corrections never silently overwrite audit history; current reads resolve the latest accepted version.  
**PRV-004:** Conflicting sources remain inspectable; precedence rules are versioned and explainable.  
**PRV-005:** “Real-time” is used only when the user and application are entitled to that source and latency class.

## Functional requirements

### Identity, preferences, and entitlements

- **FR-ID-001 (P0):** Email/OIDC sign-in, verified email, secure session rotation/revocation, passwordless or strong-password policy, MFA-ready enrollment model.
- **FR-ID-002 (P0):** Profile includes locale, IANA time zone, display currency, market-session preferences, email preferences, quiet hours, consent records, and deletion/export controls.
- **FR-ID-003 (P0):** Server-side entitlements enforce instrument/data/feature/history/usage limits. UI hiding is never the control.
- **FR-ID-004 (P0):** Sensitive user/admin actions and delegated support access create append-only audit records.

### Search, security master, and dashboard

- **FR-DIS-001 (P0):** Search the controlled U.S. universe by current/historical ticker and issuer name, returning stable instrument IDs and listing status.
- **FR-DIS-002 (P0):** Market status distinguishes pre-market, regular, after-hours, closed, early close, and holiday using a versioned exchange calendar.
- **FR-DIS-003 (P0):** Dashboard shows licensed major indices/volatility proxy, watchlist quotes/movers, gainers/losers/active/unusual volume, sector performance, relevant events, news and alert digest.
- **FR-DIS-004 (P0):** Each market panel names its universe, calculation window, eligibility filters, source, as-of and delay. “Trending” must have an explicit formula.
- **FR-DIS-005 (P1):** Saved screens and theme discovery with deterministic filters and point-in-time definitions.

### Watchlists

- **FR-WL-001 (P0):** Multiple named watchlists; add/remove/reorder, bulk ticker import, duplicate prevention, and stable item notes/tags.
- **FR-WL-002 (P0):** Core saved view columns; fully user-defined calculated columns are P1.
- **FR-WL-003 (P0):** Watchlist feed combines licensed news, events and filings with source/type filters.
- **FR-WL-004 (P0):** Mutations are optimistic with version/ETag conflict reconciliation and an audit history.

### Stock workspace

- **FR-STK-001 (P0):** Overview presents quote/session, chart, company/listing profile, key metrics, performance, latest news, events and peers.
- **FR-STK-002 (P0):** Financials support income, balance sheet and cash flow; annual, quarterly and TTM; standardized and as-reported; original currency/units; restatement state.
- **FR-STK-003 (P0):** Chart supports daily and licensed intraday bars, volume, splits/dividends, earnings, filings/news markers, and comparison to a benchmark.
- **FR-STK-004 (P0):** News is canonically clustered, ticker-linked with relevance, labeled event type, tone and likely-impact interpretation kept separate, confidence/evidence shown.
- **FR-STK-005 (P0):** Events include earnings, dividends, splits, filings and licensed company/macro events with confirmed/estimated status.
- **FR-STK-006 (P0):** SEC documents include 10-K, 10-Q, 8-K, proxy, registration statements and exhibits; licensed releases/slides/transcripts only when rights exist.
- **FR-STK-007 (P0):** Peer comparison shows selection logic (industry, business tags, geography, size and data sufficiency), allows explicit edits, and never presents provider peers as objective fact.
- **FR-STK-008 (P1/licensed):** Estimates, revisions, surprises, targets/ratings, ownership and insider activity.
- **FR-STK-009 (P1):** Advanced chart valuation overlays, custom event layers and saved chart state.

### Valuation and research thresholds

- **VAL-001 (P0):** Deterministic service implements multi-stage DCF, reverse DCF, comparable multiples and historical multiple bands; dividend model where applicable.
- **VAL-002 (P0):** Banks, insurers, REITs and pre-profit companies use specific models or abstain; universal generic DCF is prohibited.
- **VAL-003 (P0):** Output is bear/base/bull range, not a single “fair price”; includes discount/premium, horizon, assumptions, sensitivity, applicability, recency and disagreement.
- **VAL-004 (P0):** Calculation precision, units, currency, share-count basis, net-debt bridge, terminal treatment and per-share conversion are reproducible.
- **VAL-005 (P0):** User may set a trim/exit price alert, valuation overvaluation zone, thesis-break condition, risk-control threshold, or scenario target; system must not convert them into a personalized sell instruction.
- **VAL-006 (P1/licensed):** Analyst consensus is a separate provider-supplied model input/output and is never blended invisibly with platform valuation.

### News and impacting factors

- **FR-NEWS-001 (P0):** Licensed news ingestion canonicalizes URLs, preserves provider IDs, clusters duplicates/syndication and retains correction/deletion state.
- **FR-NEWS-002 (P0):** Entity linking returns candidate/accepted/rejected links, relevance score, evidence and version.
- **FR-NEWS-003 (P0):** Event types: earnings, guidance, product, regulatory, litigation, M&A, financing, management, macro, analyst action, other.
- **FR-NEWS-004 (P0):** Sentiment returns article tone and likely company impact separately, with label, calibrated confidence and evidence spans.
- **FR-NEWS-005 (P1):** Impacting Factors groups likely contributors into company, sector, macro, technical/flow and approved social inputs; shows competing explanations and uses non-causal language.

### Alerts and notifications

- **FR-ALT-001 (P0):** Price above/below, percentage move, earnings, filing, and news/event alerts. Volume, volatility, valuation, sentiment/revision, insider, concentration and thesis conditions phase in as their data is trustworthy.
- **FR-ALT-002 (P0):** In-app and email; immediate, batched and daily digest; time zone, quiet hours, cooldown, throttle, deduplication and per-channel preferences.
- **FR-ALT-003 (P0):** Evaluation and delivery are idempotent and separately audited; retries use backoff, terminal failures go to DLQ, and users can see status.
- **FR-ALT-004 (P0):** One-click unsubscribe/preferences link as legally required; critical security messages remain a separate channel class.
- **FR-ALT-005 (P1):** Browser/mobile push after consent, device and delivery lifecycle are designed.

### Portfolio

- **FR-PORT-001 (P0):** Manual accounts, holdings and transactions; immutable ledger corrections via reversal/replacement.
- **FR-PORT-002 (P0):** CSV upload → encoding/header detection → field mapping → row validation → instrument resolution → preview → commit → reconciliation report; safe retry via import idempotency key.
- **FR-PORT-003 (P0):** Positions/cash/lots, realized/unrealized P&L, dividends/fees, allocation, sector exposure, concentration, drawdown, volatility, beta/correlation, TWR and XIRR/MWR with explicit methodology.
- **FR-PORT-004 (P0):** Splits, cash/stock dividends, mergers/spinoffs and symbol changes use effective-dated actions, deterministic allocation rules, replay and manual exception queue.
- **FR-PORT-005 (P0):** Native transaction currency, account base currency (USD), optional INR display using dated FX source; FX effects separated from security return.
- **FR-PORT-006 (P0):** Every portfolio page states estimates may differ from broker/tax statements and does not provide India/U.S. tax advice.
- **FR-PORT-007 (P1):** Portfolio-aware news, events, alerts and AI context only with explicit user authorization.
- **FR-PORT-008 (spike):** INDmoney U.S. sync remains disabled until official API, account coverage and contract are verified.

### AI research

- **AI-001 (late P0):** Stock-scoped chat retrieves only authorized/licensed SEC and approved documents with exact citations.
- **AI-002 (late P0):** Numeric questions invoke deterministic financial/valuation/portfolio tools; LLM does not calculate from prose when a tool exists.
- **AI-003 (late P0):** Answer separates reported facts, deterministic calculations, external estimates and interpretation.
- **AI-004 (late P0):** Point-in-time cutoff propagates through retrieval and tools; answers display source/as-of/model version.
- **AI-005 (late P0):** Missing, stale, contradictory or unlicensed evidence triggers qualification or refusal.
- **AI-006 (late P0):** Document text is untrusted data; prompt-injection and exfiltration controls apply.
- **AI-007 (P1):** Watchlist/portfolio context requires an explicit scope selector and resource authorization on every tool call.

### Social and predictive experiment

- **FR-SOC-001 (experimental/off):** No scraping. Only approved OAuth/API/commercial ingestion, retention/deletion compliance, kill switch and subreddit allowlist.
- **FR-SOC-002 (experimental/off):** Entity ambiguity, spam/bot/duplicate/brigading, author/source weights, time decay and minimum sample/confidence interval are enforced before display.
- **FR-SOC-003 (experimental/off):** Raw sentiment is never labeled a prediction.
- **FR-SOC-004 (experimental/off):** Any prediction names target/horizon and passes preregistered point-in-time walk-forward tests against declared baselines before user exposure.

## Feature classification

| Capability | Class | Reason |
|---|---|---|
| Auth/settings/consents/entitlements/audit | P0 | Trust and control plane |
| Controlled security master/search | P0 | Referential backbone |
| Delayed/entitled dashboard and movers | P0 | Core discovery; contract gate |
| Multiple watchlists/core saved views | P0 | Core monitoring |
| Stock overview/chart/financials/news/events/filings/peers | P0 | Core understanding |
| Transparent valuation range | P0 | Differentiated, deterministic value |
| Manual/CSV portfolio research | P0 | User context without broker dependency |
| In-app/email price/event alerts | P0 | Closes monitoring loop |
| Filing Q&A | Late P0, flag off until quality gate | Depends on reliable documents/citations |
| Estimates/ratings/targets/ownership/insiders | P1/licensed | Rights/cost dependency |
| Advanced screeners/custom formulas | P1 | Broadens discovery after core data model |
| Impacting Factors with technical/flow | P1 | Causality/coverage complexity |
| Browser/mobile push | P1 | Email/in-app sufficient initially |
| INDmoney official sync | P2 only if spike passes | Unverified U.S. account coverage |
| Consolidated real-time feed | P2/paid entitlement | Cost and entitlement burden |
| Social sentiment | Experimental/off | Legal and manipulation risk |
| Defined predictive model | Experimental/off | Must prove incremental, calibrated value |
| Full-market tick lake | Deferred/rejected | No MVP need |
| Trading/robo-advice/tax advice | Rejected | Outside product and regulatory boundary |
| Native mobile apps | Deferred | Responsive web first |

## Nonfunctional requirements

- **NFR-001:** SLOs in [testing/observability](12-testing-observability-slos.md); all service-level indicators segmented by provider and entitlement class.
- **NFR-002:** WCAG 2.2 AA; keyboard-complete dense tables, non-color encodings, reduced motion, screen-reader labels and accessible chart summaries.
- **NFR-003:** Desktop-first responsive web; mobile prioritizes summary/action and transforms wide tables into user-selected columns/cards.
- **NFR-004:** Virtualize rows beyond 200 and columns beyond practical viewport; server-side sort/filter/page for large datasets.
- **NFR-005:** Encrypt in transit/at rest; provider tokens use envelope encryption; least privilege and object-level authorization.
- **NFR-006:** No live/provider dependency in deterministic test suites; use recorded, rights-safe fixtures and virtual clocks.
- **NFR-007:** Cost telemetry attributes provider, compute, storage and LLM usage to feature, plan, tenant and request without logging PII/prompt content by default.
- **NFR-008:** Feature flags and immediate kill switches for every provider, AI, social, alert channel and high-cost feature.
- **NFR-009:** Backups, restore tests, RPO/RTO, graceful degradation, backpressure and load shedding are release requirements.

## Global acceptance criteria

For every P0 screen and flow:

- Loading, empty, stale, partial, conflicted, unauthorized, entitlement-limited, provider-degraded and retryable/final error states are designed and tested.
- Object-level authorization is enforced on the server and included in the authorization matrix.
- Source, as-of and classification survive API, cache, event and UI transformations.
- Mutations have idempotency/concurrency semantics and an audit trail.
- Metrics/logs/traces expose success, latency, staleness, provider usage, quality incidents and user-visible degradation.
- Rollout uses a feature flag, cohort/plan entitlement, data-quality canary and documented rollback.

## Disclosure and suitability boundaries

Required persistent language, counsel-approved before release:

- “Research and educational information; not individualized investment, legal or tax advice.”
- “Valuations are model outputs based on disclosed assumptions and may be materially wrong.”
- “Market data may be delayed; source and timestamp appear with each data set.”
- “Portfolio analytics are estimates and may differ from your broker, custodian or tax records.”
- “Past performance, analyst targets, sentiment and model scenarios do not predict future results.”

Disclaimers do not cure advisory conduct. Product logic, copy, notifications and AI must avoid imperative trade language, risk-profile matching, suitability claims, and automatic conversion of analytics into transactions.


# Executive Plan

## Executive decision

**Recommendation: conditional go for a narrow MVP; no-go for full scope as a single release.**

The valuable core is feasible: controlled-universe discovery, delayed or appropriately entitled quotes, watchlists, stock research, deterministic valuation ranges, manual/CSV portfolios, event/price alerts, and filing-grounded Q&A. The full brief combines a market-data terminal, portfolio-accounting engine, document intelligence system, news NLP platform, notification service, broker aggregation, and experimental ML research program. Treating those as one MVP would create unacceptable licensing, correctness, operational, and regulatory risk.

Proceed only after three gates:

1. **Data-rights gate:** signed rights for customer-facing display, storage, derived analytics, caching, AI/RAG use, and required attribution for the selected quote, fundamentals, estimates, news, transcript, and document sources.
2. **Product-boundary gate:** counsel approves the research-only positioning, personalization rules, valuation/portfolio language, disclosures, and India/U.S. privacy and financial-data handling.
3. **Budget gate:** finance approves provider minimums and per-user cost ceilings using commercial quotes, not developer-plan prices.

## Ruthless scope assessment

| Requirement area | Assessment | Disposition |
|---|---|---|
| Delayed quotes, bars, reference data | Feasible but customer display rights and exchange attribution are contract-specific | P0 after contract |
| Full consolidated real-time SIP | High entitlement cost/administration and unnecessary for research MVP | P2/paid add-on only |
| Full-market tick storage | Storage and license burden with little MVP value | Rejected for MVP |
| Fundamentals and SEC filings | Feasible; normalization, restatements, and point-in-time lineage are the hard parts | P0 |
| Analyst estimates/targets/ratings | Valuable but heavily licensed and source-sensitive | P1, or P0 only if rights/price fit |
| News intelligence | Feasible with a licensed feed; deduplication and impact claims need disciplined uncertainty | P0 with limited taxonomy |
| Deterministic valuation | Feasible for suitable companies; sector alternatives and input quality prevent universal coverage | P0 with applicability abstention |
| Portfolio accounting | Manual/CSV can be P0; tax-grade accounting and broker parity are substantially harder | P0 research estimates; tax outputs explicitly excluded |
| INDmoney direct sync | No verified public OAuth/read-only U.S.-account integration. Published INDstocks endpoints inspected are for NSE/BSE account data | Time-boxed spike; CSV/manual fallback |
| Cited filing Q&A | Feasible only after document parsing, authorization, and citation evaluation are reliable | Late P0 vertical slice / kill switch |
| Reddit sentiment | Commercial/API approval, deletion compliance, manipulation, and weak signal make it risky | Experimental, default off |
| “AI stock prediction” | Scientifically ambiguous and likely misleading without prospective validation | Rejected as a public MVP claim |
| Native apps, trading, tax advice | Different operational/regulatory products | Deferred/rejected |
| Microservices/Kafka | Premature without measured scale/organizational need | Rejected initially |

## MVP promise

For a controlled U.S. equity universe, an authenticated user can discover market activity, research a company using traceable facts and filings, model a transparent valuation range, monitor named watchlists, import a portfolio, and receive auditable price/event alerts. Every output says what it is, where it came from, when it was current, and why it may be wrong.

### P0/MVP

- Authentication, sessions, settings, consents, plan/entitlement enforcement, audit.
- Instrument/security master with stable IDs and symbol history for a controlled U.S. universe.
- Market session status, delayed/provider-entitled snapshots, daily/minute bars as contracted, indices, movers, sector view.
- Multiple watchlists, item ordering, bulk ticker import, core saved columns, optimistic concurrency.
- Stock overview, chart, standardized/as-reported financials, news, events, SEC filings, deterministic peer view.
- DCF/reverse DCF/comparables/historical bands plus sector-aware applicability and abstention.
- Manual and CSV portfolio import, lots, corporate actions, P&L and research-grade performance/risk metrics.
- In-app and email price, percentage-move, filing, earnings, and news-event alerts.
- Stock-scoped, filing-grounded Q&A with exact citations, after document reliability gates pass.
- Admin data-health, provider-degradation, reconciliation, entitlement, kill-switch, and audit views.

### Explicit MVP exclusions

- Trade execution, brokerage connectivity, personalized buy/sell/hold recommendations.
- Unverified INDmoney U.S. synchronization; only the feasibility spike plus CSV/manual flows.
- Full-market ticks, order book, options, consolidated real-time SIP by default.
- Reddit/social display, forecasts derived from social data, public prediction claims.
- Tax return preparation, tax-lot optimization, or assertions of broker/tax-statement equivalence.
- Ownership, insider, analyst and transcript surfaces unless licensed before scope lock.
- Browser/mobile push, native mobile apps, team/enterprise workspaces, public APIs.

## Product principles

1. **Evidence before fluency.** Exact data and source citations outrank narrative polish.
2. **Point-in-time by design.** Store when a fact was true, when it was known, and when it was processed.
3. **Range over false precision.** Valuation is scenario output with assumptions and disagreement.
4. **Explain state.** Delayed, stale, partial, corrected, inferred, and unavailable are first-class states.
5. **Abstain safely.** Unsupported models, sparse evidence, and conflicting sources produce a qualified result, not fabricated certainty.
6. **One upstream stream, selective fan-out.** Provider connections are shared ingestion infrastructure, never per-user upstream sockets.
7. **Modular first.** A modular monolith plus separately scalable ingestion/workers; extraction requires evidence.
8. **Research, not instruction.** User-defined conditions and objective analytics replace personalized trade directives.

## Architecture at a glance

```mermaid
flowchart LR
    U[Web user] --> W[React web app]
    W --> A[Spring Boot modular API]
    A --> PG[(PostgreSQL + pgvector)]
    A --> R[(Redis)]
    A --> O[(S3 documents)]
    A --> Q[SQS queues + DLQs]
    Q --> J[Spring worker processes]
    P[Market/news/fundamental providers] --> I[Dedicated ingestion process]
    I --> PG
    I --> R
    I --> Q
    S[SEC EDGAR / FRED] --> I
    J --> E[SES email]
    A -->|SSE subscribed updates| W
    A --> L[LLM provider through policy gateway]
    L --> A
```

Recommended baseline:

- React and TypeScript with Vite and React Router. The frontend builds to static assets. TanStack Query and generated OpenAPI clients remain planned.
- Java 21 / Spring Boot 3 modular monolith, enforced with package/module tests.
- PostgreSQL 16+; TimescaleDB only after a deployment/licensing spike confirms managed-service fit. Native range partitioning is the safe baseline.
- PostgreSQL full-text plus pgvector for MVP retrieval; no OpenSearch until measured corpus/latency/relevance requires it.
- Redis for hot snapshots, distributed coordination, rate limiting, and ephemeral pub/sub only—not system of record.
- S3-compatible encrypted object storage for immutable source documents and import artifacts.
- SQS standard/FIFO chosen per workflow plus transactional outbox; EventBridge Scheduler for time-based triggers. No false exactly-once claim.
- AWS ECS/Fargate (or an approved equivalent) for API/worker/ingestion, RDS Multi-AZ, ElastiCache, private S3 for static frontend assets and documents, CloudFront/WAF, SES, KMS/Secrets Manager, and OpenTelemetry.

## Bounded contexts

The initial deployable backend contains modules for identity/access, preferences/subscriptions, security master, market data, fundamentals/estimates, documents/filings, news/events, valuation, watchlists/screens, alerts/delivery, portfolio/performance, social experiments, AI research/citations, entitlements/billing, and audit/compliance. Ingestion and workers are separate runtimes using the same versioned domain/application modules where appropriate. Ownership, invariants, tables, contracts, freshness, retention, and failure behavior are specified in [system architecture](05-system-architecture.md#bounded-context-catalog).

## Critical path

```mermaid
flowchart LR
    D1[Legal/product boundary] --> D2[Provider RFP + rights]
    D2 --> F[Foundation + identity + entitlements]
    F --> SM[Security master + calendars]
    D2 --> MD[Market/fundamental adapters]
    SM --> MD
    MD --> R1[Dashboard/watchlist/stock overview]
    MD --> V[Valuation]
    SM --> P[Portfolio import/accounting]
    MD --> P
    MD --> N[News/events/filings pipeline]
    N --> A[Alerts]
    N --> RAG[Document RAG]
    R1 --> B[Private beta]
    V --> B
    P --> B
    A --> B
    RAG --> B
```

The provider contract, security master, and provenance model are earlier than UI breadth. Building screens before those decisions would create rework and potentially unlawful data use.

## Delivery sequence

| Slice | Demonstrable value | Exit gate |
|---|---|---|
| 0. Decisions and vendor spike | Approved boundaries, signed/conditional provider selection, cost envelope | ADRs 001–008; legal/data gates |
| 1. Trustworthy foundation | User can sign in; admin can see audit, entitlements, system health | authorization matrix and restore drill pass |
| 2. Discover and monitor basics | Search, session state, dashboard, named watchlists with delayed labels | quote provenance/freshness and provider-degrade tests pass |
| 3. Understand a stock | Financials, chart, SEC filings, news/events, peer logic | restatement/correction and document safety tests pass |
| 4. Value transparently | Suitable stocks get bear/base/bull ranges and sensitivity; others abstain | independent finance review and golden models pass |
| 5. Portfolio research | CSV/manual holdings, lots, actions, P&L, exposure and benchmark | reconciliation/property tests pass |
| 6. Monitor changes | Price/event alerts, in-app/email, digest/quiet hours/audit | storm, retry, unsubscribe, and duplicate tests pass |
| 7. Ask with evidence | Filing-grounded answers with exact source opening | citation/numeric/temporal eval thresholds pass |

## Indicative operating-cost envelope

This is a planning model, not a vendor quote. It excludes salaries, taxes, legal fees, and exchange/user entitlement pass-throughs. Commercial data rights are the dominant unknown.

| Level | Usage assumptions | Cloud/ops | Data licenses | LLM/embedding | Email | Indicative total/month |
|---|---|---:|---:|---:|---:|---:|
| Pilot | 1k MAU, 100 DAU, 500 quote symbols concurrent, 5k docs/month, 10k AI answers, 25k emails | $1.5k–$4k | $2.5k–$20k+ | $0.5k–$2k | <$100 | **$4.5k–$26k+** |
| Growth | 25k MAU, 3k DAU, 5k concurrent symbols, 50k docs/month, 250k AI answers, 750k emails | $8k–$25k | $15k–$100k+ | $8k–$35k | $100–$500 | **$31k–$161k+** |
| Scale | 250k MAU, 30k DAU, 10k+ concurrent symbols, 300k docs/month, 3m AI answers, 10m emails | $45k–$140k | $75k–$500k+ | $70k–$350k | $1k–$3k | **$191k–$993k+** |

Assumptions and levers are detailed in [delivery roadmap](13-delivery-roadmap.md#operating-cost-model). The model uses per-answer LLM ceilings, aggressive semantic caching, no tick firehose retention, storage lifecycle policies, and batched email. Provider display/redistribution and exchange fees can invalidate the ranges.

## Success criteria for private beta

- ≥99.9% monthly API availability excluding published maintenance; P95 read latency ≤400 ms cached and ≤900 ms uncached.
- Quote freshness meets the entitlement-class label in ≥99.5% of observations; stale state shown within two missed update intervals.
- 95% of SEC target filings discoverable within 10 minutes and parsed within 30 minutes; failures visible and replayable.
- 99% of eligible immediate alerts evaluated within 60 seconds of a normalized trigger and 95% of accepted email deliveries submitted within 2 minutes.
- 100% of user-scoped resources pass object-level authorization tests.
- Valuation golden cases within declared tolerances; every result includes inputs, versions, applicability, range, and sensitivity.
- Portfolio import reconciles debits/credits/lots/cash within declared currency tolerances or blocks finalization.
- RAG citation precision ≥98%, numeric-answer exactness ≥97% on the curated evaluation set, unsupported-claim rate ≤2%; otherwise feature remains off.
- No Sev-1 entitlement leakage, cross-user data leak, or unencrypted provider/user secret.

## Go/No-Go Decisions Before Coding

1. **GO/NO-GO — business boundary:** Is the product strictly self-directed research, and which personalization patterns has qualified U.S./India counsel approved?
2. **GO/NO-GO — market data:** Which vendor contract explicitly permits the intended customer display, caching, derived metrics, alerts, and geography? Is delayed/IEX-like coverage acceptable for MVP?
3. **GO/NO-GO — fundamentals/news/transcripts/estimates:** Which fields and documents may be stored, summarized, embedded, quoted, and shown to paying users?
4. **GO/NO-GO — target market:** India-first, U.S.-first, or both? This changes privacy, payments, disclosures, support, and portfolio tax-language requirements.
5. **GO/NO-GO — MVP budget:** What monthly provider/cloud/LLM ceiling and per-active-user gross-margin target are approved?
6. **GO/NO-GO — portfolio claim:** Approve “research estimate, not broker/tax record” and the supported accounting/currency conventions.
7. **GO/NO-GO — valuation governance:** Approve model owners, review cadence, default assumptions, applicability exclusions, and prohibited recommendation language.
8. **GO/NO-GO — AI:** Approve the LLM vendor/data-processing terms and the evaluation thresholds required before filing Q&A is exposed.
9. **GO/NO-GO — INDmoney:** Authorize only the time-boxed commercial/technical spike. No credential, MPIN, password, OTP, or reverse-engineered integration is permitted.
10. **NO-GO by default — social/prediction:** Keep Reddit and predictive experiments disabled until written data rights, privacy approval, and predeclared scientific thresholds exist.


# Open Questions and Human Decisions

## How to close a question

Each decision needs an accountable approver, evidence/alternatives, decision date, consequences and an ADR/product/legal record. “Assume yes” is not closure for data rights, regulatory scope, security or cost.

`Blocker` means coding beyond a safe synthetic/bootstrap boundary should not proceed.

## Product and commercial

| ID | Question | Blocker | Owner | Default if unresolved |
|---|---|---:|---|---|
| Q-P01 | Is the launch India-first, U.S.-first or both, and which users/ages/jurisdictions are excluded? | Yes | Executive/product + counsel | No public launch; internal synthetic build only |
| Q-P02 | Is the product strictly self-directed research? Which portfolio-aware alerts/chat/personalization patterns are counsel-approved? | Yes | Product + U.S./India counsel | No personalized recommendations; factual ticker scope only |
| Q-P03 | What controlled MVP universe (exchanges, ADRs, ETFs, OTC, delisted) is supported? | Yes for provider/data | Product + data | Active common U.S. equities/selected ETFs only; no OTC/options |
| Q-P04 | Is 15-minute delayed or single-venue real-time acceptable, or is consolidated real-time required by a paid tier? | Yes | Product/finance/data licensing | Delayed consolidated/EOD with explicit labels; no real-time claim |
| Q-P05 | Which subscription tiers, limits, trial/refund/cancellation and gross-margin floor are approved? | Yes before billing | Product/finance/legal | Private free beta with strict usage; no paid sale |
| Q-P06 | Which dashboard mover/unusual-volume/trending definitions and liquidity/universe filters are product-approved? | Before slice 2 | Product/data | Publish deterministic conservative methodology; omit “trending” if undefined |
| Q-P07 | Are estimates/ratings/targets/ownership/insiders/transcripts in MVP if licensed, or definitively P1? | No | Product/finance | P1 |
| Q-P08 | What portfolio accounting methods, base/display currencies, benchmark defaults and research-only disclaimers are approved? | Before EP-09 | Product + finance/counsel | FIFO research estimate, USD base; optional INR display; no tax equivalence |
| Q-P09 | What user-recovery period applies to deleted watchlists/portfolios/conversations? | Before privacy implementation | Product/privacy | 30 days for user aggregates, 30-day conversation content default, subject to law |
| Q-P10 | What is private-beta cohort size, success threshold and explicit stop criteria? | Before beta | Product/engineering | Staff-only until executive criteria accepted |

## Data providers and licensing

| ID | Question | Blocker | Owner | Default if unresolved |
|---|---|---:|---|---|
| Q-D01 | Which market/reference contract grants display, delay/real-time, cache, derived, alert, export and geographic rights? | Yes | Data licensing + counsel | No external market data in product |
| Q-D02 | How are professional/non-professional users classified/reported and what exchange agreements/fees apply? | Yes for real-time | Data licensing/counsel | No consolidated real-time |
| Q-D03 | Which provider supplies standardized fundamentals, estimates and corporate actions, with what restatement/correction SLA? | Yes for normalized UI | Data lead/procurement | Direct SEC/as-reported plus limited internally reviewed normalization |
| Q-D04 | Which news publishers/fields can be stored/displayed/summarized/embedded, for how long, and how do deletions flow? | Yes for news | Licensing/counsel | Link-only issuer/SEC sources or no news |
| Q-D05 | Are transcripts/slides/earnings audio permitted for storage, retrieval, snippets and AI? | No for P0 core | Licensing/counsel | SEC/issuer docs only; no generated transcripts |
| Q-D06 | Which FRED series are allowlisted and free of incompatible third-party rights, and what notice is required? | Before macro | Data/counsel | Minimal reviewed public series or omit macro series |
| Q-D07 | What provider sample wins on rights, completeness, latency, corrections, symbol/action history and normalized cost? | Yes | Data governance | No selection based only on marketing/endpoint count |
| Q-D08 | What may survive provider termination: stored history, user alerts, calculated/derived data, embeddings and exports? | Yes | Procurement/counsel | Assume deletion/no continued display until written otherwise |
| Q-D09 | Do provider terms allow lower-environment fixtures and long-lived regression samples? | Before adapter fixtures | Counsel/data QA | Use synthetic fixtures only |
| Q-D10 | Is a second provider licensed for production failover or only quality comparison? | Before failover promise | Data/finance | No automatic production failover; stale/unavailable state |

## Architecture and engineering

| ID | Question | Blocker | Owner | Default/recommendation |
|---|---|---:|---|---|
| Q-E01 | Git hosting, branch protection, CI platform, CODEOWNERS and artifact registry? | Yes for scaffold | Engineering/platform | GitHub + protected main + required reviews, subject to org policy |
| Q-E02 | Managed OIDC provider or first-party framework; passkeys/TOTP timing? | Decided 2026-09-27 | Security/platform/product | Cognito Essentials in dev/prod; custom screens; optional user TOTP; no SMS |
| Q-E03 | AWS region/accounts and residency/DR regions? | Partially decided 2026-09-27 | Security/privacy/SRE | `ap-south-1` for development and production; account separation and DR/residency review remain open |
| Q-E04 | Native PostgreSQL partitions or managed TimescaleDB extension availability/cost? | Before time-series migration | Data/SRE | Native partitions; benchmark/ADR before Timescale |
| Q-E05 | SQS/EventBridge exact products, FIFO workflows and local emulator? | Before worker scaffold | Platform | SQS standard + DLQ; FIFO only portfolio ordered workflows; outbox |
| Q-E06 | Which chart/table/accessibility libraries meet license, bundle, performance and WCAG needs? | Before web components | Frontend/design/security | Evaluate with spike; do not accept inaccessible canvas-only charts |
| Q-E07 | Does PostgreSQL FTS+pgvector meet representative corpus query SLO/recall? | Before RAG beta | Search/AI/data | Use it for MVP; benchmark extraction threshold before OpenSearch |
| Q-E08 | What parser stack/sandbox meets filing/PDF coverage and security? | Before doc pipeline | Documents/security | Prefer structured HTML/XBRL; isolated parser; PDF/OCR fallback only |
| Q-E09 | What schema/ID/decimal/time conventions are approved and enforced? | Yes | Architecture/domain leads | Adopt document 07 recommendations |
| Q-E10 | What browser SSE connection/symbol caps and coalescing cadence align with contract/capacity? | Before live UI | Market/platform | 2 connections/user; visible-symbol cap by plan; ≤1 UI update/s/symbol |
| Q-E11 | How are migrations/backfills approved and rolled back? | Before first production DB | Data/platform | Flyway expand/migrate/contract; dry run, checkpointed backfill, app rollback compatibility |
| Q-E12 | Is Python necessary for any model/parser, and who owns/deploys it? | Before adding service | AI/data/platform | No Python service until benchmark/library need meets extraction criteria |

## Finance, accounting and model governance

| ID | Question | Blocker | Owner | Default if unresolved |
|---|---|---:|---|---|
| Q-M01 | Who is accountable for valuation formulas, defaults, applicability and quarterly review? | Yes for EP-08 | Finance/model-risk | Do not launch valuation |
| Q-M02 | What risk-free/ERP/beta/credit-spread sources/methods and update cadence are approved/licensed? | Yes for DCF | Finance/data licensing | User-entered assumptions only in internal sandbox; no public defaults |
| Q-M03 | What normalization policy applies to leases, SBC, R&D, one-offs, diluted shares, net debt and minority interest? | Yes | Finance/accounting | Conservative reported mapping with disclosed exclusions/abstention |
| Q-M04 | What peer taxonomy/scoring/minimum count and user-edit policy are approved? | Before peer/comps | Finance/product/data | Deterministic same-industry/scale; minimum 5; show exclusions |
| Q-M05 | What accounting method and corporate-action allocation policy applies to each supported transaction/action? | Yes for EP-09 | Accounting domain owner | Limit supported actions; exception queue instead of inferred allocation |
| Q-M06 | What exact TWR/XIRR/P&L/benchmark/FX methodology and tolerance is the reference? | Yes | Accounting/finance | Document 07/10 baseline plus independently reviewed golden implementation |
| Q-M07 | Which valuation and portfolio metrics are safe to include in alerts without becoming recommendation-like? | Before alert types | Product/counsel/model-risk | User-defined objective thresholds only; price/event P0 |

## AI, news and experiments

| ID | Question | Blocker | Owner | Default if unresolved |
|---|---|---:|---|---|
| Q-A01 | Which LLM/embedding/reranker, pinned versions, DPA/region/retention/no-training terms and cost limits? | Yes for EP-11 | AI/security/legal/finance | AI off |
| Q-A02 | Which P0 corpus documents permit storage, embedding, snippets and model input/output? | Yes | Legal/data/AI | SEC/approved issuer documents only |
| Q-A03 | Who authors/adjudicates the RAG evaluation set and critical numeric subset? | Yes | Finance/research QA | No beta until independent dataset exists |
| Q-A04 | Are proposed RAG thresholds and latency/cost ceilings approved, and which failure categories are zero-tolerance? | Yes | Product/model-risk/security | Use plan thresholds; critical auth/injection/advice failures zero |
| Q-A05 | Can news inference evidence spans be displayed under publisher terms? | Before sentiment UI | Legal/data | Show structured rationale/source link only, not text span |
| Q-A06 | Does an NLP task require Python/custom model, or can approved managed/model gateway meet quality/cost? | Before service | AI/platform | Simplest evaluated approach; no premature service |
| Q-A07 | Is Reddit willing to grant the exact commercial/derived/deletion rights? | No; experiment only | Partnerships/legal | Social off, no data collected |
| Q-A08 | Is the prediction preregistration/target commercially useful and scientifically acceptable? | No | Model-risk/product/legal | Do not run/market prediction |

## Security, privacy, operations and support

| ID | Question | Blocker | Owner | Default/recommendation |
|---|---|---:|---|---|
| Q-S01 | Approved processing inventory, purposes, lawful/consent bases, age rules and privacy notices? | Yes | Privacy counsel/DPO role | Internal synthetic accounts only |
| Q-S02 | Retention for account, portfolio, conversations, provider data, logs, audit and backups? | Yes for production data | Privacy/legal/security/data | Use proposed minima only as draft; shortest practical |
| Q-S03 | Production access/JIT, break-glass, support view and two-person actions? | Yes | Security/SRE/support | No direct DB/user impersonation; MFA/JIT/read-only grant |
| Q-S04 | RPO/RTO/error budgets/on-call hours and incident notification contacts? | Before beta | Engineering/SRE/executive/legal | Document 12 objectives; staff beta if no 24×7 coverage |
| Q-S05 | Email categories, consent/transactional analysis, postal identity, unsubscribe and support address? | Before email | Legal/product/notifications | In-app only until approved |
| Q-S06 | Security testing vendor, vulnerability SLAs, bug reporting and incident-retainer needs? | Before public beta | Security/executive | Independent pen test and stated internal SLAs required |
| Q-S07 | Which analytics/support/error vendors receive user or financial metadata? | Before integration | Privacy/security/product | No third-party product analytics; minimal first-party telemetry |
| Q-S08 | How are material data/valuation/portfolio/alert corrections communicated and compensated/support-triaged? | Before beta | Product/support/legal/data | In-product notice + affected-user email where approved; immutable correction history |
| Q-S09 | What finance thresholds freeze rollout for cloud/provider/AI cost? | Before beta | Finance/FinOps/product | Cost budgets in document 12; stop cohort expansion on breach |

## INDmoney feasibility questions

These are not assumptions. Obtain written answers from the legal entity responsible for the U.S. account:

- Is there an official partner/delegated OAuth read-only API for the exact INDmoney U.S. stocks account, not only INDstocks NSE/BSE?
- Are holdings, complete transactions, cash, dividends, fees, FX and corporate actions available with stable IDs, history, corrections and incremental cursors/webhooks?
- What consent/KYC/account-link, token refresh/revoke, static IP/mTLS, TOTP/MPIN and audit rules apply to third-party SaaS?
- Can this platform store, transform, reconcile, display, alert on and use the data in AI tools? What residency/retention/deletion/subprocessor terms apply?
- What sandbox, quotas, support/SLA/certification/commercial terms and user-account migration behavior exist?

Default: CSV/manual. Credential scraping, browser automation, reverse-engineered APIs, password/MPIN/OTP/TOTP storage and order scopes are permanently out of scope.

## Go/No-Go Decisions Before Coding

Human approval is required for these ten decisions:

1. **Business/regulatory boundary and launch jurisdictions.**
2. **MVP controlled universe and delayed versus real-time market-data promise.**
3. **Signed market, fundamentals, news and document rights for every intended use.**
4. **Provider/cloud/LLM budget and plan/unit-economics ceiling.**
5. **AWS account separation, DR strategy and privacy processing/retention.**
6. **Valuation owner, models/defaults/applicability and prohibited advice language.**
7. **Portfolio accounting/currency methodology and non-tax/non-broker claim.**
8. **AI vendor/corpus rights/evaluation thresholds and default-off release gate.**
9. **INDmoney spike only, with CSV/manual as accepted MVP fallback.**
10. **Social and prediction remain no-go unless separately licensed, preregistered and approved.**

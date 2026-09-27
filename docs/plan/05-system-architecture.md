# System Architecture

## Architecture drivers

1. Data rights and entitlements vary by provider, user, geography, latency and use (display, non-display, derived, AI).
2. Financial facts change through restatements/corrections; “as known at time” matters.
3. Market/news/filing bursts are spiky; user traffic must not backpressure upstream ingestion without control.
4. Alerts, portfolio actions and notifications require idempotent effects and audit, not fictitious exactly-once delivery.
5. Numeric/valuation/accounting correctness must stay deterministic and independently testable.
6. AI is a consumer of authorized tools/evidence, not an alternate database or calculator.
7. MVP team and operational budget favor a modular monolith; a few runtime profiles need independent scaling/lifecycle.

## System context

```mermaid
flowchart LR
    INVESTOR[Self-directed investor] -->|HTTPS / SSE| PLATFORM[Stock Intelligence Platform]
    OPS[Operations and compliance] -->|MFA / HTTPS| PLATFORM
    PLATFORM -->|Licensed REST / WebSocket / files| MARKET[Market, fundamental, news and calendar providers]
    PLATFORM -->|Fair-access HTTPS / RSS / indexes| SEC[SEC EDGAR]
    PLATFORM -->|Approved-series HTTPS| FRED[FRED / ALFRED]
    PLATFORM -->|OIDC and email APIs| IDP[Identity and email providers]
    PLATFORM -->|Minimized authorized prompts| LLM[Approved LLM and embedding provider]
    PLATFORM -.->|Spike only; official contract/API required| IND[INDmoney / INDstocks]
```

## Container/runtime architecture

```mermaid
flowchart TB
    USER[User] -->|HTTPS| WEB[Next.js web / BFF]
    WEB -->|Typed HTTPS| API[Spring Boot application API]
    API -->|SSE snapshots and job state| WEB
    API --> PG[(PostgreSQL + pgvector)]
    API --> REDIS[(Redis hot cache / fan-out)]
    API -->|Policy-gated requests| AI[Approved AI provider]
    PROVIDERS[Providers / SEC / FRED] -->|REST / WebSocket / files| INGEST[Spring Boot ingestion runtime]
    INGEST -->|Normalized state + outbox| PG
    INGEST --> REDIS
    INGEST --> QUEUE[SQS queues + DLQs]
    QUEUE --> WORKER[Spring Boot worker runtime]
    WORKER -->|Idempotent effects| PG
    WORKER --> OBJECT[(S3 object storage)]
    WORKER --> MAIL[SES email]
    WEB --> OTEL[OpenTelemetry pipeline]
    API --> OTEL
    INGEST --> OTEL
    WORKER --> OTEL
```

### Why these runtime boundaries

- **API:** latency-sensitive, user-authenticated, horizontally scalable, no provider socket ownership.
- **Ingestion:** long-lived provider connections, provider-specific rate/reconnect/cursor behavior, and a scaling/failure profile independent of users.
- **Worker:** burst absorption, backoff, CPU-heavy parsing/calculation and provider delivery retries.
- **Web:** cacheable shell/SSR and interactive client state without sharing backend credentials.

They may share versioned Java modules but never in-process memory assumptions. Each runtime is independently deployable and uses durable contracts.

## Proposed module dependency rule

Each bounded context has `domain`, `application`, `ports`, and `adapters`. Domain packages depend on no Spring/provider SDK. Cross-context synchronous calls use a published application interface; cross-context propagation uses an outbox event. Database ownership is logical even in one PostgreSQL cluster: context repositories cannot query another context’s private tables. Approved read models are built from events or explicit query ports.

```text
apps/api | apps/worker | apps/ingestion
       ↓ composition only
modules/<context>/adapters
       ↓
modules/<context>/application + ports
       ↓
modules/<context>/domain
```

ArchUnit/module tests enforce forbidden dependencies. Shared code is limited to technical primitives (`Money`, `InstrumentId`, `ProvenanceRef`, event envelope), not shared business repositories.

## Major ingestion sequence

```mermaid
sequenceDiagram
    participant P as Provider/SEC
    participant I as Ingestion adapter
    participant QG as Quality gate
    participant DB as PostgreSQL
    participant O as Outbox
    participant R as Redis
    participant Q as SQS
    participant W as Worker/read-model consumer

    P-->>I: WS message / REST page / file
    I->>I: Persist request metadata + raw checksum/object ref
    I->>I: Map provider symbol to stable listing/instrument
    I->>QG: Validate schema, time, units, sequence, entitlement
    alt valid or quarantinable warning
        QG->>DB: Upsert versioned normalized record + lineage + cursor
        DB->>O: Insert domain event in same transaction
        I->>R: Update latest snapshot with source timestamp
        O->>Q: Relay versioned event (at least once)
        Q->>W: Deliver event
        W->>DB: Idempotent projection/calculation/evaluation
    else invalid/unmapped
        QG->>DB: Quality incident + quarantine reference
        QG-->>I: Do not advance unsafe cursor
    end
```

### Ingestion rules

- Persist `provider_request`, response status, rate headers, cursor/watermark, raw checksum and schema version. Raw payload storage follows license/PII minimization—metadata alone when raw retention is prohibited.
- Normalize provider timestamps to UTC while retaining original exchange zone/sequence/conditions.
- A symbol is never an identity. Resolve `(provider, provider_symbol, effective_time)` to a listing and stable instrument; ambiguous mappings quarantine.
- Accept corrections as new versions with `available_from`; do not mutate history invisibly.
- Advance cursors in the same transaction as accepted writes where possible. Otherwise use a replay overlap window and natural-key deduplication.
- Redis updates occur after the durable write or carry a version that readers validate; database is authoritative.

## Alert evaluation and delivery

```mermaid
sequenceDiagram
    participant E as Normalized domain event
    participant X as Alert evaluator
    participant DB as PostgreSQL
    participant O as Outbox/SQS
    participant D as Delivery worker
    participant C as In-app/SES channel

    E->>X: Quote/event/fact update (eventId)
    X->>DB: Load active rules indexed by subject/type
    X->>X: Evaluate with event time, source/entitlement, cooldown
    X->>DB: INSERT evaluation UNIQUE(ruleId,eventId,predicateVersion)
    alt triggered and not suppressed
        X->>DB: INSERT notification intent + outbox atomically
        O->>D: Deliver intent (may duplicate)
        D->>DB: Claim channel attempt using idempotency key
        D->>C: Send with provider idempotency/custom header where supported
        C-->>D: Accepted / retryable / terminal
        D->>DB: Record attempt, provider ID and final state
    else false/suppressed
        X->>DB: Record reason and source value
    end
```

For price-like rules, trigger on a crossing unless configured for repeated state. Late/out-of-order events cannot retrigger an older watermark. Corrections create an explicit reevaluation reason. Immediate delivery, digest aggregation and in-app state are separate effects with separate idempotency keys.

## Domain/event map

```mermaid
flowchart TB
    IAM[Identity & access] --> PREF[Preferences/subscriptions]
    IAM --> ENT[Entitlements/billing]
    SM[Security master] --> MD[Market data]
    SM --> FUND[Fundamentals/estimates]
    SM --> DOC[Documents/filings]
    SM --> NEWS[News/events]
    MD --> VAL[Valuation]
    FUND --> VAL
    FUND --> PEER[Peer read model]
    DOC --> AI[AI research/citations]
    FUND --> AI
    VAL --> AI
    NEWS --> AI
    IAM --> WL[Watchlists/screens]
    SM --> WL
    WL --> ALERT[Alerts/delivery]
    MD --> ALERT
    NEWS --> ALERT
    DOC --> ALERT
    VAL --> ALERT
    IAM --> PORT[Portfolio/performance]
    SM --> PORT
    MD --> PORT
    FUND --> PORT
    PORT --> ALERT
    PORT --> AI
    SOCIAL[Social experiments] -. approved signal .-> NEWS
    AUDIT[Audit/compliance] --- IAM
    AUDIT --- ENT
    AUDIT --- ALERT
    AUDIT --- AI
```

Arrows indicate allowed information flow, not direct table access.

## Bounded-context catalog

The following compact catalog is normative. Table names are logical; physical details are in [domain model](07-domain-model-and-data-schema.md).

| Context | Aggregates/entities and invariants | Owned tables | Public commands, queries, events | External deps | Cache/freshness | Retention/failure |
|---|---|---|---|---|---|---|
| Identity & access | `User`, `Session`, `RoleBinding`, `Consent`; verified unique login identity; session hashes only; consent versions immutable | `users`, `external_identities`, `sessions`, `roles`, `role_bindings`, `consents` | `Register`, `RevokeSession`, `RecordConsent`; `GetCurrentUser`; `UserRegistered`, `SessionRevoked`, `ConsentChanged` | OIDC/email | session/authz cache ≤5m, revoke push immediately | account tombstone per policy; fail closed on auth/authz |
| Preferences & subscriptions | `UserPreferences`, `ChannelPreference`; valid IANA zone; quiet-hour interval; channel consent | `user_preferences`, `notification_preferences`, `subscriptions` | `UpdatePreferences`; `GetPreferences`; `PreferencesChanged` | none | cache ≤15m, invalidate event | life of account + audit; use safe defaults if optional data absent |
| Security master | `Instrument`, `Listing`, `SymbolMapping`, `ExchangeCalendar`; symbol intervals cannot overlap for provider/listing; stable IDs survive renames/delistings | `instruments`, `listings`, `exchanges`, `symbol_mappings`, `trading_sessions` | `ResolveSymbol`, `ApplyCorporateIdentityChange`; `SearchInstruments`, `GetSession`; `ListingChanged`, `TradingSessionChanged` | reference vendors, exchanges | search index ≤15m; calendar annually + corrections | permanent history; ambiguous mapping quarantines dependent data |
| Market data | `QuoteSnapshot`, `BarSeries`, `CorporateAction`; unique source/instrument/event-time/sequence; bar interval valid; correction versioned | `quotes`, `bars`, `corporate_actions`, `market_data_lineage`, `ingestion_cursors` | `IngestQuote/Bar/Action`; `GetSnapshot/Bars/Movers`; `QuoteUpdated`, `BarFinalized`, `CorporateActionDeclared/Corrected`, `ProviderDegraded` | licensed market provider | Redis latest seconds; DB bars by entitlement; labels exact | snapshots 30–90d, bars per contract; stale-last-good with marker, never silently cross-provider |
| Fundamentals & estimates | `FinancialPeriod`, `Statement`, `FactSeries`, `EstimateSeries`, `AnalystTargetSet`; units/period/consolidation; standardized facts link as-reported source; revisions versioned | `financial_periods`, `statements`, `financial_facts`, `fact_versions`, `estimates`, `analyst_targets` | `IngestFacts/Estimates`; `GetStatements/Metrics`; `FundamentalsRestated`, `EstimateRevised` | SEC XBRL, licensed vendor | latest statements hours; immutable historical reads cache days | permanent PIT facts subject rights; source conflict flagged and precedence recorded |
| Documents & filings | `Document`, `DocumentVersion`, `Section`, `Chunk`; accession/source uniqueness; safe MIME/size; chunks trace to immutable bytes | `documents`, `document_versions`, `document_sections`, `document_chunks`, `embeddings`, `document_parse_runs` | `Discover/Fetch/Parse/Embed`; `GetDocument/Section/Search`; `FilingDiscovered`, `DocumentIngested`, `DocumentParseFailed` | SEC, licensed issuers/transcripts, S3 | metadata minutes; signed object URLs short; search after complete index | filings long-term; licensed docs by contract; partial versions not searchable, failure replayable |
| News & event intelligence | `Article`, `CanonicalCluster`, `EntityLink`, `ExtractedEvent`, `SentimentAssessment`; canonical URL/source ID uniqueness; evidence offsets valid; tone ≠ impact | `news_articles`, `news_clusters`, `news_cluster_members`, `news_entity_links`, `sentiment_assessments`, `extracted_events` | `Ingest/Cluster/Link/Classify`; `GetTickerNews/Factors`; `NewsClustered`, `EventExtracted`, `SentimentUpdated` | licensed news, NLP model | ticker feed 1–5m; cluster invalidation event | body/snippet per rights; deletions/takedowns propagate; NLP failure shows article without inference |
| Valuation | `ValuationRun`, `Scenario`, `AssumptionSet`, `ModelVersion`; immutable run; deterministic inputs; applicability must pass; currency/share basis coherent | `valuation_models`, `assumption_sets`, `valuation_runs`, `valuation_scenarios`, `valuation_outputs` | `Compute/SaveScenario`; `GetLatest/GetRun`; `ValuationRecomputed`, `ValuationRejected` | market/fundamental query ports | cache by input hash/model; invalidate on source version | user runs account life; reproducibility bundle; fail with reason, never fallback to invented price |
| Watchlists & screens | `Watchlist`, `WatchlistItem`, `SavedView`, `ScreenDefinition`; owner scoped; unique item; order rank unique/versioned; filter AST validated | `watchlists`, `watchlist_items`, `saved_views`, `saved_screens`, `watchlist_audit` | `Create/Add/Remove/Reorder`; `Get/List/EvaluateScreen`; `WatchlistChanged`, `ScreenSaved` | security master, entitlement | per-user cache ≤5m; ETag invalidation | soft-delete 30d then purge; conflict returns current version/diff |
| Alerts & delivery | `AlertRule`, `Evaluation`, `NotificationIntent`, `Delivery`; deterministic predicate version; evaluation and channel attempts unique; unsubscribe honored | `alert_rules`, `alert_evaluations`, `notification_intents`, `deliveries`, `delivery_attempts` | `Create/Pause/TestRule`, `Deliver`; `ListRules/History`; `AlertTriggered`, `DeliverySucceeded/Failed` | context events, SES | active-rule index ≤1m; preferences push | evaluations 13m recommended/legal review; deliveries ≥24m; queue/DLQ, retries and visible terminal state |
| Portfolio & performance | `Portfolio`, `Account`, `Ledger`, `ImportJob`, `LotBook`, `PerformanceSeries`; balanced cash/security effects; immutable transactions; no negative lots unless allowed; actions replay deterministically | `portfolios`, `portfolio_accounts`, `portfolio_transactions`, `transaction_lots`, `position_snapshots`, `portfolio_valuations`, `benchmarks`, `import_jobs`, `import_rows` | `Import/CommitTransaction/ApplyAction/Revalue`; `GetPositions/Performance/Risk`; `PortfolioImported`, `TransactionPosted`, `CorporateActionApplied`, `PortfolioRevalued` | market/FX/security master; official broker only if approved | user summary minutes; intraday marks by entitlement | ledger life+policy; raw uploads short; reconciliation failure blocks commit, valuation can remain stale-labelled |
| Social/experiments | `SocialSourcePolicy`, `PostReference`, `AggregateSignal`, `Experiment`, `ModelVersion`, `Prediction`; approved source only; deletion cascades; min sample/confidence; PIT features | `social_posts`, `social_aggregates`, `social_signals`, `model_versions`, `experiments`, `predictions` | `Ingest/Delete/Aggregate/RunExperiment`; `GetSignal`; `SocialSignalUpdated`, `ExperimentEvaluated` | approved Reddit/commercial API | no P0 cache; time-decayed | minimal contract retention; kill switch/deletion; feature absent on failure |
| AI research & citations | `Conversation`, `Message`, `ToolCall`, `CitedClaim`; all resources user scoped; tool authorization every call; claim type/citation required | `conversations`, `messages`, `tool_calls`, `cited_claims`, `ai_evaluations` | `Ask/Cancel/DeleteConversation`; `GetConversation`; `AnswerGenerated`, `AnswerRefused`, `BudgetExceeded` | retrieval/query ports, approved LLM | retrieval cache by auth/corpus/cutoff; answer cache only identical safe scope | configurable 30d/account; vendor outage returns no synthetic answer; tool/citation trace retained per policy |
| Entitlements, billing & usage | `Plan`, `EntitlementGrant`, `Meter`, `BillingAccount`; deny by default; grant interval/subject; usage atomic/idempotent | `plans`, `entitlements`, `billing_accounts`, `usage_meters`, `usage_events` | `Grant/Revoke/Consume`; `CheckEntitlement/GetUsage`; `EntitlementChanged`, `UsageLimitReached` | payment provider, provider rights catalog | local decision cache ≤1m; revoke push | financial/legal retention; fail closed for premium/licensed access, fail open only preapproved free features |
| Audit & compliance | `AuditRecord`, `DataQualityIncident`, `ProviderRequest`; append-only, actor/reason/resource/trace; no sensitive payload | `audit_logs`, `provider_requests`, `data_quality_incidents`, `legal_holds` | `Record/ResolveIncident/PlaceHold`; `SearchAudit/GetIncident`; `IncidentOpened/Resolved` | SIEM/ticketing | no user cache; admin query indexes | policy/legal hold; telemetry loss pages ops and sensitive operation fails where audit is mandatory |

## Public context invariants worth enforcing in code

- User-owned resources carry `owner_user_id`; repositories require an authorization scope, not a naked ID.
- Entitlement checks evaluate `(subject, data product, use, geography, latency, time)`; “has premium” is insufficient.
- Instrument identity is permanent; listing/symbol is effective-dated. Delisted instruments remain resolvable.
- Every time-series point has source event time and platform availability time. “Latest” is explicitly by one of them.
- Monetary calculations use decimal and currency; per-share calculations name diluted/basic share basis and split adjustment.
- Portfolio transaction correction appends reversal/replacement; no direct edits to posted ledger effects.
- AI tool output includes authorization decision and provenance reference; generated text cannot elevate entitlement.

## Transactional outbox and event delivery

1. Domain state and `outbox_event` insert commit in one PostgreSQL transaction.
2. Relay claims rows with `FOR UPDATE SKIP LOCKED`, sends to SQS, then records publish attempt. Crash windows can duplicate; consumers must be idempotent.
3. Consumer inbox/effect table has unique `(consumer, event_id, effect_key)`. Business writes and inbox completion share a transaction.
4. Standard queues handle high-volume coalescible facts; FIFO/message-group ordering is reserved for per-portfolio ledger/action sequences or workflows that truly require it.
5. DLQ redrive is an explicit admin action with a reason and replay batch ID. Poison messages never loop indefinitely.
6. Events are immutable facts; corrections use a new event referencing `supersedesEventId`.

## REST versus SSE/WebSocket

- **REST** for all queries and commands; cursor pagination for mutable feeds, keyset pagination for large stable tables.
- **SSE** for user-facing quote snapshots, notification state and job progress. It fits server-to-client updates, browser reconnection, HTTP infrastructure and no client messaging need.
- Client subscribes to visible/owned symbols through an authenticated REST command or SSE query; server enforces caps and emits coalesced snapshots (for example max 1 UI update/s/symbol).
- **WebSocket is not justified for MVP user UI.** Use upstream WebSockets inside ingestion where providers supply them. Revisit client WebSocket only for true bidirectional collaboration/high-frequency requirements.
- Resume uses SSE event IDs for ephemeral gaps; client refetches REST after retention gap. Redis pub/sub is not durable delivery.

## Cache hierarchy and invalidation

| Layer | Content | Key requirements | TTL/invalidation |
|---|---|---|---|
| Browser/TanStack | User query snapshots | user/resource/entitlement/source version | stale times by data class; invalidate mutations/SSE |
| CDN | Public shell/static assets; no personalized market data by default | locale/build hash | immutable assets; short HTML |
| Next.js server | Non-sensitive composition only | never share user/entitlement content across cache key | tag/version invalidation |
| Redis | latest quotes, sessions, active rule indexes, rate limits, small read models | provider/source/latency/entitlement version | quotes expire after expected cadence×2; event invalidation |
| PostgreSQL materialized/read model | movers, latest facts, portfolio summaries | source/model/cutoff versions | incremental events; scheduled full reconcile |
| Semantic/result cache | approved RAG retrieval/tool results | user auth scope, corpus version, cutoff, question normalization, model/tool version | corpus/permission change invalidates |

Cache entries carry source as-of and quality state. Serving cached content never resets freshness. On cache failure, use bounded database fallback and load shedding; do not stampede providers.

## Backpressure and load shedding

- Provider adapters have token buckets, bounded buffers, heartbeat/sequence monitoring, circuit breakers and reconnect jitter.
- Raw high-rate updates are coalesced into latest quote snapshots and licensed bars before user fan-out. Preserve only contracted granularity.
- Queue depth/age controls autoscaling. When thresholds breach, priority order is: security/entitlement and corporate actions → filings/news/events → alerts → portfolio → interactive RAG → batch enrichment/backfills.
- Shed optional NLP, embeddings, historical backfills and broad screen recomputes first. Never drop silently; record a gap/quality incident and replay where rights allow.
- API returns `429` with retry metadata for user/plan rate limits and `503` problem details for degraded dependencies. Reads may serve last-good with visible staleness.

## Provider outage, disagreement and correction strategy

- Circuit breaker per endpoint/data product, not one global vendor switch.
- Primary/secondary failover occurs only when both contracts permit the use and the UI/API source/latency changes explicitly.
- Do not splice same-day price series from different methodologies without a discontinuity marker.
- Source precedence is configurable by field/universe and versioned. Authoritative SEC reported facts can supersede vendor normalization only after mapping validation.
- Nightly reconciliation compares completeness, monotonic sequences, OHLC invariants, action factors, statement equations and selected cross-provider tolerances.
- Corrections emit domain events; derived bars, metrics, valuations, portfolios and alerts are selectively recomputed. Alert correction notices do not pretend the original delivery never occurred.

## Search and RAG storage decision

MVP uses PostgreSQL full-text (`tsvector`/GIN), metadata filters and pgvector HNSW/IVFFlat as benchmarked. This minimizes duplicated authorization and operational systems. Introduce OpenSearch only if a representative corpus proves one or more:

- P95 hybrid query cannot meet 750 ms at target corpus/concurrency after indexing/query tuning.
- Required highlighting, aggregations, language analysis or relevance controls are materially inadequate.
- PostgreSQL search workload threatens transactional SLOs despite replicas/resource isolation.
- Corpus exceeds agreed index/backup/maintenance envelope.

An extraction ADR must include dual-write/backfill, authorization filter correctness, cutover and rollback.

## Service extraction criteria

A module becomes an independent service only when an ADR demonstrates at least one strong driver and the operational cost is accepted:

| Driver | Evidence example |
|---|---|
| Distinct scaling | Sustained ingestion/AI CPU or connection counts cannot be isolated by runtime replicas/resources |
| Fault/security isolation | Parser processes untrusted files needing sandbox/account separation; provider secret blast radius |
| Lifecycle/deployment | Provider connection must survive API deploys or model service releases independently |
| Data ownership | Independent team owns schema/SLO and synchronous coupling is removed |
| Regulatory boundary | Licensed dataset must live in segregated account/network/region |
| Technology necessity | A validated model/library requires Python and cannot meet requirements through offline export or JVM implementation |

Extraction requires versioned API/events, owned datastore boundary, migration/backfill, observability, on-call owner, cost model and rollback. Kafka is considered only when measured throughput, long replay, retention and multi-consumer fan-out exceed SQS/outbox capabilities; team competency and 24×7 operations are explicit costs.

## AWS deployment topology

```mermaid
flowchart TB
    DNS[Route 53] --> CF[CloudFront + WAF]
    CF --> ALB[Public ALB]
    subgraph VPC[Application VPC across 3 AZs]
        subgraph PUB[Public subnets]
            ALB
            NAT[NAT or egress controls]
        end
        subgraph PRIV[Private application subnets]
            WEB[ECS web tasks]
            API[ECS API tasks]
            ING[ECS ingestion tasks]
            WRK[ECS worker tasks]
        end
        subgraph DATA[Isolated data subnets]
            RDS[(RDS PostgreSQL Multi-AZ)]
            REDIS[(ElastiCache Redis)]
        end
    end
    ALB --> WEB
    WEB --> API
    API --> RDS
    API --> REDIS
    ING --> RDS
    ING --> REDIS
    ING --> SQS[SQS + DLQs]
    SQS --> WRK
    WRK --> RDS
    WRK --> S3[(Versioned encrypted S3)]
    WRK --> SES[SES]
    API --> LLM[Approved LLM via controlled egress]
    SEC[Providers/SEC/FRED] --> ING
    KMS[KMS + Secrets Manager] --> API
    KMS --> ING
    KMS --> WRK
    OTEL[OTel collector] --> OBS[CloudWatch + metrics/traces/SIEM]
    WEB --> OTEL
    API --> OTEL
    ING --> OTEL
    WRK --> OTEL
```

### Environments and resilience

- Separate AWS accounts for production, staging, development/sandbox and security/log archive. No production data copied to lower environments without approved de-identification.
- IaC owns network, compute, storage, IAM, WAF, queues, dashboards and alarms. Manual console changes are detected and reconciled.
- Production spans ≥2 AZs; RDS Multi-AZ plus point-in-time recovery, S3 versioning/object lock where justified, queue DLQs and infrastructure backups.
- MVP regional DR: infrastructure reproducible in a second region; database snapshot/log copy and S3 replication per approved RPO. Active-passive failover runbook is tested at least twice yearly.
- Egress allowlists/VPC endpoints reduce SSRF/exfiltration surface. Ingestion fetcher and document parser have separate IAM roles and network policy.

## Architecture acceptance criteria

- A context/module ownership test prevents cross-context repository access.
- Synthetic provider flow proves lineage and freshness from raw/request metadata to UI.
- Duplicate and out-of-order events produce one business effect and correct watermarks.
- Provider circuit open serves explicitly stale/partial reads without crossing entitlement/source boundaries.
- Kill switches independently disable provider ingest, AI, social, alert evaluation and each delivery channel.
- Restore drill meets approved RPO/RTO; replay from outbox/queue and provider overlap does not duplicate business effects.
- Security tests prove user A cannot infer or access user B’s watchlist, portfolio, import, alert, conversation or citation.

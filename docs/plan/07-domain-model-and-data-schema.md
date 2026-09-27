# Domain Model and Logical Data Schema

## Modeling principles

1. **Stable identity:** UUID primary keys identify platform objects; tickers and provider IDs are effective-dated aliases.
2. **Point-in-time:** store event/effective time, provider availability/publication time and platform ingestion/availability time.
3. **Version, do not erase:** reported facts, documents, provider records and calculations retain correction/restatement lineage.
4. **Source-separated:** provider/source record and transform version are part of uniqueness where relevant; disagreements are not overwritten.
5. **Money is typed:** `numeric(38,12)` amount plus ISO currency; share/quantity precision is `numeric(38,12)`; ratios have named scale.
6. **UTC storage:** `timestamptz` UTC; IANA/exchange zones are stored only as interpretation metadata. Dates remain `date` when no instant exists.
7. **Tenant/user scope:** every user-owned aggregate carries `owner_user_id`; access paths include it. Future organization tenancy requires an ADR/migration, not nullable ambiguous ownership now.
8. **Lineage:** every externally sourced or derived record points to a source/lineage row and algorithm/model version.
9. **No table sharing by accident:** PostgreSQL schemas align with logical contexts; cross-context foreign keys are limited to stable shared IDs, not repository joins.

## Common columns and types

| Concept | Logical columns |
|---|---|
| Entity key | `id uuid` (UUIDv7 recommended), primary key |
| Optimistic concurrency | `row_version bigint not null` or aggregate event version |
| User lifecycle | `created_at`, `updated_at`, `deleted_at nullable`; partial unique indexes exclude deleted rows |
| Business validity | `effective_from`, `effective_to` half-open interval `[from,to)` |
| Knowledge validity | `available_from`, `available_to` half-open interval; latest has infinity/null |
| Provider lineage | `source_provider_id`, `source_record_id`, `source_as_of`, `ingested_at`, `provider_request_id`, `raw_sha256`, `transform_version` |
| Quality | `quality_state`, `quality_flags jsonb`, `data_classification`, `latency_class` |
| Audit actor | `actor_type`, `actor_id`, `reason_code`, `trace_id`, request metadata with PII redaction |

Use PostgreSQL range exclusion constraints where effective intervals may not overlap. Use database enums sparingly; prefer checked text/reference tables when contract evolution is likely.

## ER model

The diagram shows aggregate relationships, not every operational table or field.

```mermaid
erDiagram
    USERS ||--o{ SESSIONS : owns
    USERS ||--o{ CONSENTS : grants
    USERS ||--o{ ROLE_BINDINGS : assigned
    ROLES ||--o{ ROLE_BINDINGS : contains
    USERS ||--o{ ENTITLEMENTS : receives
    PLANS ||--o{ ENTITLEMENTS : defines
    USERS ||--|| USER_PREFERENCES : configures

    INSTRUMENTS ||--o{ LISTINGS : has
    EXCHANGES ||--o{ LISTINGS : lists
    LISTINGS ||--o{ SYMBOL_MAPPINGS : aliases
    EXCHANGES ||--o{ TRADING_SESSIONS : schedules
    INSTRUMENTS ||--o{ QUOTES : quoted
    INSTRUMENTS ||--o{ BARS : charted
    INSTRUMENTS ||--o{ CORPORATE_ACTIONS : affected

    INSTRUMENTS ||--o{ FINANCIAL_PERIODS : reports
    FINANCIAL_PERIODS ||--o{ STATEMENTS : contains
    STATEMENTS ||--o{ FINANCIAL_FACTS : contains
    INSTRUMENTS ||--o{ ESTIMATES : estimated
    INSTRUMENTS ||--o{ ANALYST_TARGETS : targeted

    INSTRUMENTS ||--o{ DOCUMENTS : files
    DOCUMENTS ||--o{ DOCUMENT_VERSIONS : versions
    DOCUMENT_VERSIONS ||--o{ DOCUMENT_SECTIONS : divides
    DOCUMENT_SECTIONS ||--o{ DOCUMENT_CHUNKS : chunks
    DOCUMENT_CHUNKS ||--o{ EMBEDDINGS : embeds

    NEWS_CLUSTERS ||--o{ NEWS_CLUSTER_MEMBERS : groups
    NEWS_ARTICLES ||--o{ NEWS_CLUSTER_MEMBERS : joins
    NEWS_ARTICLES ||--o{ NEWS_ENTITY_LINKS : mentions
    INSTRUMENTS ||--o{ NEWS_ENTITY_LINKS : linked
    NEWS_ARTICLES ||--o{ SENTIMENT_ASSESSMENTS : assessed
    NEWS_ARTICLES ||--o{ EXTRACTED_EVENTS : yields
    INSTRUMENTS ||--o{ EXTRACTED_EVENTS : concerns

    USERS ||--o{ WATCHLISTS : owns
    WATCHLISTS ||--o{ WATCHLIST_ITEMS : contains
    INSTRUMENTS ||--o{ WATCHLIST_ITEMS : follows
    WATCHLISTS ||--o{ SAVED_VIEWS : renders

    USERS ||--o{ ALERT_RULES : owns
    ALERT_RULES ||--o{ ALERT_EVALUATIONS : evaluates
    ALERT_EVALUATIONS ||--o{ NOTIFICATION_INTENTS : creates
    NOTIFICATION_INTENTS ||--o{ DELIVERIES : delivers

    USERS ||--o{ PORTFOLIOS : owns
    PORTFOLIOS ||--o{ PORTFOLIO_ACCOUNTS : contains
    PORTFOLIO_ACCOUNTS ||--o{ PORTFOLIO_TRANSACTIONS : records
    PORTFOLIO_TRANSACTIONS ||--o{ TRANSACTION_LOTS : opens_closes
    INSTRUMENTS ||--o{ PORTFOLIO_TRANSACTIONS : trades
    PORTFOLIOS ||--o{ POSITION_SNAPSHOTS : snapshots
    PORTFOLIOS ||--o{ PORTFOLIO_VALUATIONS : values
    BENCHMARKS ||--o{ PORTFOLIO_VALUATIONS : compares

    INSTRUMENTS ||--o{ VALUATION_RUNS : values
    VALUATION_RUNS ||--o{ VALUATION_SCENARIOS : includes
    VALUATION_MODELS ||--o{ VALUATION_RUNS : executes

    USERS ||--o{ CONVERSATIONS : owns
    CONVERSATIONS ||--o{ MESSAGES : contains
    MESSAGES ||--o{ TOOL_CALLS : invokes
    MESSAGES ||--o{ CITED_CLAIMS : states
    DOCUMENT_CHUNKS ||--o{ CITED_CLAIMS : supports

    SOCIAL_POSTS ||--o{ SOCIAL_AGGREGATES : aggregates
    INSTRUMENTS ||--o{ SOCIAL_AGGREGATES : concerns
    MODEL_VERSIONS ||--o{ PREDICTIONS : generates
    EXPERIMENTS ||--o{ PREDICTIONS : evaluates

    PROVIDERS ||--o{ PROVIDER_REQUESTS : receives
    PROVIDERS ||--o{ INGESTION_CURSORS : tracks
    PROVIDER_REQUESTS ||--o{ DATA_QUALITY_INCIDENTS : may_open
    USERS ||--o{ AUDIT_LOGS : subject
```

## Identity, preferences and entitlements (`iam`, `entitlement`)

| Table | Important columns and constraints | Index/retention notes |
|---|---|---|
| `iam.users` | `id`, normalized/verified email reference, `status`, `locale`, `created_at`, `deletion_requested_at`; unique normalized email while active | Do not store unnecessary profile data; tombstone/pseudonymize after deletion obligations |
| `iam.external_identities` | `user_id`, `issuer`, `subject`, `email_at_link`, `linked_at`; unique `(issuer, subject)` | Never trust login email without issuer verification |
| `iam.sessions` | `user_id`, hashed refresh/session token, `issued_at`, `expires_at`, `last_seen_at`, `revoked_at`, device/IP risk metadata | Index active token hash and `(user_id, revoked_at)`; expired rows 90d unless incident/legal hold |
| `iam.roles` | `id`, unique `code`, description, permission-set version | Seeded/config-controlled |
| `iam.role_bindings` | `user_id`, `role_id`, scope JSON, `effective_from/to`, grant actor/reason | Exclusion for overlapping duplicate grants; permanent privileged audit |
| `iam.consents` | `user_id`, `purpose_code`, `policy_version`, `state`, `captured_at`, `withdrawn_at`, `evidence` | Append-only; unique active purpose/version; retain legal evidence |
| `iam.user_preferences` | `user_id` PK, IANA `time_zone`, `display_currency`, density/locale, `row_version` | One-to-one; validate currency/time zone |
| `iam.notification_preferences` | `user_id`, `channel`, `category`, enabled, quiet hours/time zone, digest cadence, consent basis | Unique `(user_id, channel, category)`; unsubscribe changes audited |
| `entitlement.plans` | `id`, `code`, `version`, active interval, public metadata | Plan versions immutable once sold |
| `entitlement.plan_features` | `plan_id`, `data_product`, `action/use`, `limit`, latency/history class, geography | Unique dimension tuple; rights catalog drives seeds |
| `entitlement.entitlements` | subject user, feature/data product/use, source contract, grant interval, limit/override | Query index on active user+feature; no grant beyond contract interval |
| `entitlement.usage_events` | idempotency key, user, meter, amount, occurred/recorded time, source trace | Range partition monthly; retain billing/audit policy |
| `entitlement.usage_meters` | user+meter+period, consumed/reserved, version | Unique period; atomic updates or append-derived |

Email should be encrypted/tokenized where operationally appropriate and excluded from general logs/analytics.

## Security master and calendars (`reference`)

| Table | Important columns and constraints | Index/partition notes |
|---|---|---|
| `reference.instruments` | `id`, `instrument_type`, issuer/legal name, domicile, sector/industry taxonomy+version, primary currency, active state | Trigram/FTS name index; stable forever, no delete on delisting |
| `reference.exchanges` | `id`, MIC, name, IANA zone, country, calendar source/version | Unique MIC |
| `reference.listings` | `id`, instrument, exchange, currency, primary flag, listed/delisted dates, share class, CIK/FIGI/ISIN/CUSIP where licensed | Unique `(exchange_id, listing_identity, listed_date)`; indexes instrument, active exchange |
| `reference.symbol_mappings` | provider, provider symbol/ID, listing, effective range, mapping status/confidence/reviewer | Exclusion: no overlap for `(provider, provider_symbol)`; lookup GiST on range |
| `reference.trading_sessions` | exchange, trade date, phase windows JSON or normalized child table, holiday/early-close reason, source/version | Unique `(exchange_id, trade_date)`; prepopulate, correction audit |
| `reference.peer_memberships` | subject instrument, peer instrument, method/version, score, reason features, effective/available ranges | Unique per method/version/cutoff; index subject+score |

Identifier rights are contractual; do not expose licensed identifiers just because stored internally.

## Market data (`market`)

| Table | Important columns and constraints | Index/partition/retention |
|---|---|---|
| `market.quotes` | listing/instrument, provider, source event time, received time, sequence, bid/ask/last/sizes, session, conditions, currency, latency/quality, version | Partition by event month and hash/listing if needed; unique provider natural event key; 30–90d raw snapshots per contract |
| `market.quote_latest` | listing+provider/latency key, latest values, source/received times, sequence/version | Small current table plus Redis; conditional update prevents older sequence overwrite |
| `market.bars` | instrument/listing, provider, interval, start/end, OHLCV/VWAP/trades, session scope, adjustment state/version | Partition by interval then month/year; unique source+listing+interval+start+adjustment+version; compression/lifecycle |
| `market.corporate_actions` | instrument/listing, provider/source ID, type, announcement/ex/record/pay/effective dates, factor/cash/currency, status, supersedes, lineage | Unique provider source record+version; indexes instrument+effective/ex date |
| `market.adjustment_factors` | instrument, action/version, effective date, price/share factors, method version | Rebuildable; unique input-version hash |
| `market.fx_rates` | base/quote currency, provider, instant/date, rate, type (spot/reference), quality | Unique pair/provider/time; retain rates used by portfolio valuations permanently by reference/version |
| `market.index_constituents` | index instrument, constituent, weight, effective/available ranges, provider | PIT intervals; rights-controlled |

Do not store full ticks in MVP. `quotes` can be a sampled/auditable snapshot stream; bars and current snapshots support product needs.

## Fundamentals and estimates (`fundamental`)

| Table | Important columns and constraints | Index/retention |
|---|---|---|
| `fundamental.financial_periods` | instrument, fiscal year/quarter, period start/end, filed date, form, accession/document, annual/quarterly/TTM class, currency, restatement link | Unique source instrument+period+form+filed version; permanent PIT |
| `fundamental.statements` | period, statement type, standardized/as-reported, consolidation, source/transform version | Unique period+type+representation+version |
| `fundamental.financial_facts` | statement/period, taxonomy/concept, normalized metric code nullable, value numeric/text, unit, scale, dimensions JSONB, source context ID, available range, quality | Index instrument via period, metric+period, GIN dimensions only if query need; permanent/versioned |
| `fundamental.fact_derivations` | output fact/metric, formula/version, ordered input fact IDs, rounding/unit policy | Reproducibility; immutable |
| `fundamental.metric_snapshots` | instrument, metric code, period/cutoff, value/unit, input hash, computed time | Rebuildable read model; unique input hash |
| `fundamental.estimates` | instrument, provider, metric, fiscal period, statistic (low/mean/median/high), contributor count, value/unit, estimate/publication/as-of time, version | PIT range partitions by as-of year; rights-based retention |
| `fundamental.estimate_revisions` | estimate series identity, prior/new value/count, provider event time, available time | Append-only |
| `fundamental.analyst_targets` | instrument, provider, firm/analyst ID if licensed, target/rating/action, horizon/currency, announced/as-of, supersedes | P1; entitlements/attribution; identity access-controlled |

Statement equation checks and concept/unit mapping outcomes live in data-quality tables, not hidden in parser logs.

## Documents, sections, chunks and retrieval (`document`)

| Table | Important columns and constraints | Index/retention |
|---|---|---|
| `document.documents` | instrument/issuer, source, source document/accession ID, type/form, title, filed/published/period dates, canonical URL, rights policy, current version, status | Unique `(source, source_document_id)`; indexes instrument+date/type |
| `document.document_versions` | document, version/source URL, S3 object key, SHA-256, MIME, bytes, retrieved time, supersedes, malware/safety state, parse state | Unique document+hash; immutable object; restricted/quarantine buckets separated |
| `document.document_sections` | version, parent, ordinal, stable section path, heading, page range, char/token ranges | Unique version+section path/ordinal; FTS index |
| `document.document_chunks` | section, ordinal, text or licensed text reference, token count, page/char offsets, parser/version, ACL/right policy | Unique section+ordinal+parser; GIN `tsvector`; no chunk before parse complete |
| `document.embeddings` | chunk, embedding model/version/dimension, vector, content hash, created time | Unique chunk+model+content hash; HNSW after benchmark; deletion cascades on right/takedown |
| `document.parse_runs` | document version, parser/container version, started/ended, result, warnings/errors, page/section counts | Operational retention ≥13m |
| `document.citation_anchors` | chunk/section, exact locator JSON, display/source URL, content hash, license display policy | Stable across answer retention; invalidated/versioned on document correction |

Object keys never come directly from user URLs. Original document objects are private, encrypted and served only through authorization-checked short-lived access or safe rendered views.

## News and events (`news`)

| Table | Important columns and constraints | Index/retention |
|---|---|---|
| `news.news_articles` | provider/source ID, canonical URL/hash, source domain, title/snippet/body ref per rights, author, published/discovered/updated times, language, rights, deletion/status, lineage | Unique provider+source ID; unique canonical hash only as clustering signal; date partitions; retention by contract |
| `news.news_clusters` | id, representative member, cluster fingerprint, first/latest publication, status, algorithm/version | Index latest time; representative can change via version/audit |
| `news.news_cluster_members` | cluster, article, similarity/reason, joined time, algorithm | Unique article per active algorithm; retain decisions for evaluation |
| `news.news_entity_links` | article/cluster, instrument/entity, relevance, evidence spans, candidate status, resolver version | Index instrument+published; thresholded accepted link unique |
| `news.sentiment_assessments` | article/cluster, target instrument, task (`TONE`,`LIKELY_IMPACT`), label, probabilities, confidence, evidence spans, model/version, evaluated time | Never overwrite model outputs; index target+time/task |
| `news.extracted_events` | article/document source, instrument nullable, event type, occurred/effective/expected times, confirmation, impacted metrics, direction, horizon, magnitude, uncertainty, evidence, model/version | Index instrument+event time/type; dedup fingerprint+version |
| `news.impact_factor_sets` | instrument, analysis interval/cutoff, categorized event IDs/features, competing explanations, summary model/version | P1; immutable/reproducible; no causal flag |

Evidence spans store offsets/content hashes only when licensed; otherwise preserve structured rationale/source link without forbidden text.

## Watchlists and screens (`watchlist`)

| Table | Important columns and constraints | Index/retention |
|---|---|---|
| `watchlist.watchlists` | owner, name, description, row version, created/updated/deleted | Partial unique lower(name) per active owner; soft delete 30d |
| `watchlist.watchlist_items` | watchlist, instrument/listing preference, fractional sort key, note/tags, added time, row version | Unique active `(watchlist_id, instrument_id)`; order index; audit mutations |
| `watchlist.saved_views` | owner/watchlist, name, columns/order/format JSON with schema version, filter/sort AST, default flag | Validate allowlisted fields/operators; partial unique name |
| `watchlist.saved_screens` | owner, name, universe/version, filter AST, columns/sort, created/deleted, last evaluated | P1; never store executable code/SQL |
| `watchlist.watchlist_audit` | aggregate/version, actor, command, before/after diff hash/safe JSON, time/trace | Append-only ≥13m |

## Alerts and notification delivery (`alert`)

| Table | Important columns and constraints | Index/partition/retention |
|---|---|---|
| `alert.alert_rules` | owner, subject type/ID, predicate type/version/config, source/latency requirement, schedule/session scope, state, cooldown, channels, row version | Partial indexes by active subject/type; validated predicate schema; soft delete |
| `alert.alert_rule_state` | rule, last watermark/value/state, last trigger, cooldown until, version | One row/rule; compare-and-set |
| `alert.alert_evaluations` | rule, trigger event ID/time, predicate version, observed inputs/provenance, result/reason, evaluated time | Unique `(rule,event,predicate_version)`; monthly partitions; ≥13m recommended |
| `alert.notification_intents` | evaluation or digest window, owner, category, rendered-data payload ref/template version, priority, scheduled/not-before, state, idempotency | Unique effect key; no raw secrets |
| `alert.deliveries` | intent, channel, destination token/ref, status, provider message ID, created/final time | Unique intent+channel+recipient; ≥24m/legal review |
| `alert.delivery_attempts` | delivery, attempt, request/response class, provider ID, retry time, error code, trace | Partition monthly; redact address/content; bounded response |
| `alert.in_app_notifications` | owner, intent, title/body structured refs, created/read/dismissed/expiry | User index unread+created; retention configurable |

## Portfolio and performance (`portfolio`)

| Table | Important columns and constraints | Index/retention |
|---|---|---|
| `portfolio.portfolios` | owner, name, base currency, accounting method, benchmark, inception, row version, deleted | Partial unique name per user; soft delete/recovery |
| `portfolio.accounts` | portfolio, name, type, broker label (plain user-entered), native currency, external connector ref nullable | No credential columns; unique active name |
| `portfolio.transactions` | account, immutable external/import/user idempotency key, type, instrument, trade/settle time, quantity, price/currency, gross/net, fees/taxes, cash currency, action link, status, reverses/replaces ID, source | Unique `(account, idempotency_key)`; indexes time/instrument; retain account/legal policy |
| `portfolio.ledger_entries` | transaction, account subledger, instrument/currency, debit/credit quantity/amount, effective time, posting version | Entries balance per transaction/currency rules; immutable |
| `portfolio.transaction_lots` | account/instrument, opening transaction, acquired time, original/current quantity, unit cost and currency, status | Unique opening allocation; quantity nonnegative unless supported |
| `portfolio.lot_allocations` | closing transaction, lot, quantity, proceeds/cost/realized values, method/version | Sum allocations equals close quantity within tolerance |
| `portfolio.position_snapshots` | portfolio/account/instrument, as-of/cutoff, quantity/cost/accrual, source event high-watermark, computation version | Partition by month; unique input/version; rebuildable |
| `portfolio.portfolio_valuations` | portfolio/as-of, native/base/display values, FX refs, cash flows, benchmark value, computation/input hash, quality | Daily permanent; intraday lifecycle; unique input hash |
| `portfolio.performance_points` | portfolio, frequency/date, TWR index/return, cash flow, MWR inputs ref, drawdown, benchmark/FX components, version | Partition by year; calculation version |
| `portfolio.risk_snapshots` | portfolio/as-of/window, volatility, beta, correlation, concentration, sector/factor exposure, sample/coverage, model version | Rebuildable, inputs retained |
| `portfolio.benchmarks` | stable benchmark instrument/composite, currency, methodology/source/rights, active interval | Version methodology |
| `portfolio.import_jobs` | owner/portfolio, upload object ref/hash, parser version, locale/date/number assumptions, status, totals, idempotency key, expiry | Unique user+file hash+target+intent when active; raw upload 7–30d |
| `portfolio.import_rows` | job, row number/hash, parsed normalized JSON, mapping status, errors, resolved instrument, planned transaction ID | Partition/job; delete with raw after support window except audit summaries |
| `portfolio.reconciliation_results` | job/sync run, expected/actual cash/positions, tolerances, unresolved items, status/version | Retain summary and approved adjustments |

XIRR stores convergence status, roots/initial guesses and cash-flow input hash; no value is returned when the cash-flow sign pattern has no meaningful solution.

## Valuation (`valuation`)

| Table | Important columns and constraints | Index/retention |
|---|---|---|
| `valuation.valuation_models` | model code/semantic version, sector applicability rules, formula artifact hash, owner/reviewer, active interval | Immutable released version |
| `valuation.assumption_sets` | owner nullable, instrument, model version, name, horizon, assumptions typed JSON/schema version, base source versions, created time | Validate ranges/units; public defaults separately governed |
| `valuation.valuation_runs` | instrument, model/version, cutoff, market/fundamental input refs/hash, applicability outcome/reasons, currency/share basis, status, created by/type | Unique safe cache key `(model,input_hash,assumption_hash)`; immutable |
| `valuation.valuation_scenarios` | run, bear/base/bull/custom, assumptions, enterprise/equity/per-share low/base/high, horizon, terminal contribution, confidence/limitations | Unique run+scenario; deterministic outputs |
| `valuation.sensitivity_points` | run/scenario, x/y assumption values, per-share/equity result | Composite PK; cap grid sizes |
| `valuation.model_disagreement` | instrument/cutoff, model run IDs, normalized ranges, overlap/divergence metric, explanation version | Read model; trace every component |

## AI, citations and evaluation (`research`)

| Table | Important columns and constraints | Index/retention |
|---|---|---|
| `research.conversations` | owner, scope type/authorized resource ID, title, cutoff, corpus policy/version, created/deleted | Owner+updated index; soft delete then purge per preference |
| `research.messages` | conversation, role, content encrypted/ref, status, created, model/prompt-policy version, input/output token counts, cost | No provider secrets; user retention default proposed 30d configurable |
| `research.tool_calls` | message, ordinal, tool/version, authorized scope decision, sanitized args/results refs, provenance IDs, latency/cost/status | Unique message+ordinal; retain reproducibility without unnecessary PII |
| `research.cited_claims` | message, claim ordinal/text hash/type, support status, citation anchor, source/version, entailment score/reviewer state | Every factual claim must be typed; index message/support |
| `research.ai_evaluations` | dataset/item, answer/model/prompt/retriever versions, metrics, failure labels, run ID/time | Long-lived aggregate/evaluation; test prompts controlled |

Conversation deletion cascades user content and embeddings/caches as policy requires while keeping minimal non-content audit/billing records.

## Social and predictive experiments (`social`)

| Table | Important columns and constraints | Index/retention |
|---|---|---|
| `social.social_posts` | provider post ID, source/subreddit, post/comment, parent, author pseudonymous provider ref, published/ingested/deleted, allowed content/ref, engagement snapshot, rights policy | Unique provider ID; source-time partitions; delete/tombstone/derivatives cascade per contract |
| `social.entity_links` | post, instrument, method/version, confidence, ambiguity flags/evidence | Common-word/cashtag ambiguity must resolve before accepted |
| `social.social_aggregates` | instrument, source set, window/cutoff, mentions/authors/engagement, filter counts, weighted sentiment/emotion/uncertainty/intent, confidence interval, version | Unique feature input/version; minimum sample state |
| `social.social_signals` | aggregate, signal label/value, eligibility, divergence inputs, display state, version | No prediction label for sentiment |
| `social.model_versions` | model code/version, artifact/data/feature hashes, training cutoff, model card/ref, approval/status | Immutable; registry integration |
| `social.experiments` | hypothesis, target/horizon, preregistered thresholds, splits, baselines, metrics, owner/approval, status | Cannot edit thresholds after run starts; amendments versioned |
| `social.predictions` | experiment/model, instrument, feature cutoff, target interval, prediction/probability, realized label when available, created time | Unique model+instrument+cutoff+target; PIT-only features |

## Provider operations, quality and audit (`ops`)

| Table | Important columns and constraints | Index/partition/retention |
|---|---|---|
| `ops.providers` | legal/provider code, dataset, contract/rights policy version, status, support ref | No secrets; immutable contract references |
| `ops.provider_requests` | provider/endpoint, request class/hash, started/ended, status, rate metadata, bytes/records, cursor, error class, trace; never API key/full sensitive payload | Daily/monthly partitions; hot 30d, aggregate ≥13m |
| `ops.ingestion_cursors` | provider/feed/partition, committed cursor/watermark, overlap, last success/heartbeat, version | Unique feed partition; compare-and-set |
| `ops.raw_objects` | provider request, S3 key/hash/bytes/MIME, rights/retention class, quarantine/safety, expires | Delete via lifecycle; immutable hash |
| `ops.data_quality_incidents` | provider/product/entity/time range, severity/type, detected/resolved, status, evidence, user impact, owner, replay ID | Index open severity/product; retain ≥24m |
| `ops.reconciliation_runs` | rule/version, source sets, cutoff, counts/diffs/tolerances, status, incident link | Append-only; trend metrics |
| `ops.audit_logs` | occurred/recorded, actor/subject/resource/action/outcome/reason, safe diff hash, trace/request/session IDs, source IP risk token | Monthly partitions/WORM export; privileged access; policy ≥24m |
| `ops.outbox_events` | event ID/type/version/aggregate/version, payload/ref, occurred/available, attempts/published | Partition; delete/archive after all retention/replay windows |
| `ops.consumer_effects` | consumer, event, effect key, status/result hash, processed time | Unique composite; retention covers replay window |
| `ops.feature_flags` | key, environment, typed value/rules, version, changed by/reason/time | All changes audit; emergency kill switches protected |

## Partitioning and scale policy

- Start with native PostgreSQL declarative partitions for `bars`, sampled `quotes`, provider requests, audit, evaluations, usage, news and portfolio time series.
- Partition keys must match dominant pruning predicates. Do not partition small configuration/entity tables.
- Precreate partitions through an audited job; missing future partition is a paging condition. Default partitions are monitored and drained.
- Retention drops whole partitions only after rights/legal-hold checks. S3 lifecycle moves permitted raw artifacts to colder classes.
- TimescaleDB is optional. Adopt only if managed extension support, backup/restore, cost, compression and operational testing beat native partitions; record ADR.
- Read replicas may serve non-point-in-time-heavy research queries only with replica-lag surfaced and no read-after-write assumption.

## Index strategy

- B-tree: ownership/resource access, active status, time/cursor, instrument/date, provider/source ID.
- Partial indexes: `deleted_at IS NULL`, active alerts, unread notifications, current versions.
- GiST exclusion/range: symbol and entitlement validity; vector HNSW only after recall/latency benchmark.
- GIN: instrument/company search `tsvector`, document/news FTS, narrowly justified JSONB dimensions. Avoid indiscriminate GIN on large payloads.
- Keyset indexes match API order and stable tiebreaker, e.g. `(published_at DESC, id DESC)`.
- Index creation on large tables is concurrent/online through expand-contract migrations and observed for bloat/write cost.

## Soft delete, erasure and audit

- Soft delete is for recoverable user aggregates (`watchlists`, `portfolios`, `conversations`, rules) with a short documented recovery window.
- Provider/fact history uses version/tombstone semantics, not user-style soft delete.
- Privacy erasure removes or irreversibly pseudonymizes user content/identifiers from active systems and propagates to caches, search, vectors, objects and approved downstreams. Backups expire on schedule and prevent restoration to active use without replaying deletion ledgers.
- Audit logs record who/what/when/outcome/reason and content hashes/safe diffs, not secrets, raw tokens, full prompts, document bodies or unnecessary portfolio details.
- Legal holds are explicit records checked by purge jobs and accessible only to authorized roles.

## Data-quality invariants and reconciliation

- OHLC: `low <= open/close/high`, nonnegative volume, interval/session/time-zone correctness.
- Quotes: bid/ask sanity (locked/crossed may be valid with condition), monotonic provider sequence where promised, stale heartbeat detection.
- Statements: assets ≈ liabilities + equity within source/rounding tolerance; cash flow bridges; shares/EPS/unit/sign mappings; amendment version.
- Corporate actions: factors positive, dates logical, duplicates/corrections linked, portfolio quantities/cost basis conserved under declared method.
- Portfolio: ledger balance, lot open-close quantities, cash-flow inclusion, benchmark/FX coverage and position reconciliation.
- News: source ID uniqueness, canonicalization version, valid evidence offsets, cluster/entity precision sample.
- RAG: every displayed citation resolves to the exact authorized document version and content hash.

Failed invariants quarantine or downgrade quality; they do not silently coerce values to make checks pass.


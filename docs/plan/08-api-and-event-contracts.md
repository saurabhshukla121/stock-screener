# API and Event Contracts

## Contract principles

- Base path `/api/v1`; breaking resource/semantic changes require a new major version or an additive migration window.
- OpenAPI is the source for REST shapes; JSON Schema is the source for async event payloads. Generated clients do not replace consumer contract tests.
- JSON uses camelCase externally and UTC RFC 3339 timestamps. Dates without times are ISO `YYYY-MM-DD`.
- IDs are opaque UUID strings. Ticker may be accepted only as search input/alias, never as resource identity.
- `Money` is `{ "amount": "123.4500", "currency": "USD" }`; decimals serialize as strings.
- Commands use `Idempotency-Key` for safely repeatable creation/commit. Responses bind the key to a request hash; reuse with different body returns `409`.
- Optimistic resources return `ETag`; mutation requires `If-Match`. Missing precondition on conflict-sensitive endpoints returns `428`.
- Errors use `application/problem+json` (RFC 9457) with stable `code`, safe `detail`, `traceId`, optional field errors and `retryAfter`.
- Sensitive resource lookup returns `404` for not-owned/not-visible resources to reduce object enumeration.

## Common metadata

```json
{
  "data": {},
  "meta": {
    "requestId": "0199...",
    "generatedAt": "2026-09-27T12:00:00Z",
    "partial": false,
    "warnings": [],
    "nextCursor": null
  }
}
```

`warnings` has stable codes such as `STALE_PROVIDER_DATA`, `PARTIAL_NEWS`, `ESTIMATED_EVENT_DATE`, `SOURCE_DISAGREEMENT`, and `ENTITLEMENT_REDACTED`.

### Provenance reference

```json
{
  "classification": "PROVIDER_SUPPLIED",
  "sourceProvider": "contract-data-product-code",
  "sourceRecordId": "opaque-source-id",
  "sourceUrl": null,
  "sourceAsOf": "2026-09-27T11:59:57Z",
  "effectivePeriod": { "start": "2026-09-27T11:59:00Z", "end": "2026-09-27T12:00:00Z" },
  "ingestedAt": "2026-09-27T11:59:58.102Z",
  "computedAt": null,
  "latencyClass": "DELAYED_15M",
  "qualityState": "FRESH",
  "transformVersion": "quote-normalizer/1.3.0",
  "modelVersion": null,
  "attribution": ["Provider attribution text/id"],
  "confidence": null,
  "limitations": ["Consolidated data delayed at least 15 minutes"]
}
```

The API may deduplicate repeated provenance using top-level `included.provenance[id]` and `provenanceRef`, but clients must always be able to resolve it in the same response.

## Authentication, preferences and entitlement endpoints

| Method/path | Auth | Request → response | Errors | Idempotency/page/cache | Suggested limit |
|---|---|---|---|---|---|
| `GET /me` | User | — → profile, preferences summary, active entitlements | `401` | `private, no-store`; ETag profile | 60/min/user |
| `PATCH /me/preferences` | User | typed patch + `If-Match` → preferences | `400`, `412`, `428` | idempotent patch; no-store | 20/min |
| `GET /me/sessions` | User | — → active/recent sessions | `401` | no-store; cursor | 20/min |
| `DELETE /me/sessions/{id}` | Owner | — → `204` | `404`, `409` current-session policy | naturally idempotent; emits revoke | 10/min |
| `GET /me/entitlements` | User | — → feature/data/history/latency limits and usage | `401` | private max-age ≤30s, versioned | 30/min |
| `POST /me/export` | User | export scope → async job | `409` existing, `429` | `Idempotency-Key`; status URL | 2/day |
| `POST /me/deletion-request` | User + reauth | confirmation → pending request | `400`, `409` | `Idempotency-Key`; no-store | 2/day |
| `POST /auth/logout` | User | — → `204` | — | revoke session; no-store | 20/min |

OIDC callback/session issuance may be implemented by the chosen identity framework and is not exposed as an ad hoc password API without ADR/security design.

## Search, discovery and market endpoints

| Method/path | Auth | Request → response | Errors | Idempotency/page/cache | Suggested limit |
|---|---|---|---|---|---|
| `GET /instruments/search?q=&cursor=` | User + universe entitlement | query, optional types/exchange/status → stable instrument/listing matches | `400`, `429`, `503` | cursor; private `max-age=30`; source version | 120/min |
| `GET /market/session?exchange=XNAS` | User | exchange/date → current phase, next transition, holiday/early close | `404`, `503` | public/private by license; `max-age=60` | 120/min |
| `GET /market/indices` | User + data entitlement | configured index set → snapshots | `403 ENTITLEMENT_REQUIRED`, `503` | `max-age` by latency; ETag snapshot version | 120/min |
| `GET /market/movers?kind=&universe=&cursor=` | User | kind/universe/min-liquidity/window → ranked metrics + methodology | `400`, `403`, `503` | cursor; cache until next refresh; PIT cutoff | 60/min |
| `GET /market/sectors?taxonomy=` | User | taxonomy/cutoff → sector performance and coverage | `400`, `503` | ETag by cutoff/version; ≤60s intraday | 60/min |
| `GET /calendar?from=&to=&scope=&cursor=` | User | range (bounded), watchlist/portfolio/instruments/types → events | `400`, `404`, `413` | cursor; private `max-age=60`; scope auth | 60/min |
| `GET /stream` | User + entitlements | `topics=quotes,notifications,jobs` and approved subscription token/ref → SSE | `400`, `401`, `403`, `429` | resume via `Last-Event-ID`; REST refetch after gap | 2 connections/user |

SSE never accepts arbitrary instrument IDs without checking user visibility/plan symbol caps. Payloads are coalesced snapshots, not a licensed raw tape.

## Stock workspace endpoints

| Method/path | Auth | Request → response | Errors | Idempotency/page/cache | Suggested limit |
|---|---|---|---|---|---|
| `GET /instruments/{id}` | User + universe | profile/listings/status | `404`, `403` | ETag reference version; hours | 120/min |
| `GET /instruments/{id}/snapshot` | User + quote entitlement | session-aware quote/key metrics with independent provenance | `404`, `403`, `503` | cache per latency class; no timestamp refresh on hit | 120/min |
| `GET /instruments/{id}/bars?interval=&from=&to=&adjustment=` | User + history entitlement | bounded time range → bars | `400`, `403 HISTORY_LIMIT`, `413`, `503` | cursor for large ranges; immutable historical cache by version | 60/min |
| `GET /instruments/{id}/financials?statement=&periodicity=&representation=&cursor=` | User | statement periods/facts | `400`, `404`, `403`, `503` | period keyset; ETag source versions; days until restatement | 60/min |
| `GET /instruments/{id}/metrics?asOf=` | User | reported/calculated metrics at cutoff | `400`, `404`, `422 insufficient data` | PIT cache input hash | 60/min |
| `GET /instruments/{id}/estimates?metric=&cursor=` | Licensed entitlement | consensus/revisions/surprises | `403`, `404`, `503` | cursor; provider cadence/rights cache | 30/min |
| `GET /instruments/{id}/news?from=&eventType=&cursor=` | User + news | canonical clusters/entity links/sentiment | `400`, `403`, `503` | keyset `(publishedAt,id)`; `max-age=60` | 60/min |
| `GET /instruments/{id}/events?from=&to=&cursor=` | User | confirmed/estimated events | `400`, `403`, `503` | cursor; ETag versions | 60/min |
| `GET /instruments/{id}/documents?type=&from=&cursor=` | User + document rights | metadata/parse/index status | `400`, `403`, `503` | keyset; metadata cache minutes | 60/min |
| `GET /documents/{documentId}/sections/{sectionId}` | User + doc/version rights | safe rendered section + anchors | `403`, `404`, `409 processing`, `451 unavailable for legal reasons` | immutable by content hash; no raw restricted body | 60/min |
| `GET /instruments/{id}/peers?methodVersion=` | User | peer set, scores/reasons/exclusions, data coverage | `404`, `422` | cache method+cutoff; hours/days | 30/min |

### Quote example

```json
{
  "data": {
    "instrumentId": "0199aab0-1111-7000-8000-000000000001",
    "listing": { "symbol": "ACME", "exchangeMic": "XNAS", "currency": "USD" },
    "marketPhase": "REGULAR",
    "last": { "value": "101.2400", "provenanceRef": "p-quote" },
    "change": { "value": "1.1200", "percent": "1.1185", "basis": "PREVIOUS_REGULAR_CLOSE", "provenanceRef": "p-calc" },
    "asOf": "2026-09-27T11:59:57Z"
  },
  "included": {
    "provenance": {
      "p-quote": {
        "classification": "PROVIDER_SUPPLIED",
        "sourceProvider": "market-primary",
        "sourceAsOf": "2026-09-27T11:59:57Z",
        "ingestedAt": "2026-09-27T11:59:58Z",
        "latencyClass": "DELAYED_15M",
        "qualityState": "FRESH"
      },
      "p-calc": {
        "classification": "CALCULATED",
        "computedAt": "2026-09-27T11:59:58Z",
        "transformVersion": "price-change/1.0.0",
        "qualityState": "FRESH",
        "assumptions": ["Compared with previous regular-session official close"]
      }
    }
  },
  "meta": { "requestId": "0199...", "generatedAt": "2026-09-27T12:00:00Z", "partial": false, "warnings": [] }
}
```

## Watchlist and screen endpoints

| Method/path | Auth | Request → response | Errors | Idempotency/page/cache | Suggested limit |
|---|---|---|---|---|---|
| `GET /watchlists?cursor=` | User | — → owned list summaries | `401` | cursor; private ETag | 60/min |
| `POST /watchlists` | User + plan limit | name/description → list | `400`, `409 NAME_EXISTS`, `422 LIMIT_REACHED` | `Idempotency-Key`; returns ETag | 20/min |
| `GET /watchlists/{id}?viewId=&cursor=` | Owner | list + projected items/columns | `404`, `403 data entitlement` | keyset/cursor; private no shared cache | 120/min |
| `PATCH /watchlists/{id}` | Owner | name/description + `If-Match` → list | `400`, `404`, `412`, `428` | idempotent; new ETag | 30/min |
| `DELETE /watchlists/{id}` | Owner | `If-Match` → `204` | `404`, `412` | soft delete; naturally idempotent | 10/min |
| `POST /watchlists/{id}/items` | Owner | instrument IDs/listing prefs → accepted/duplicates/rejected | `400`, `404`, `412`, `422 LIMIT_REACHED` | `Idempotency-Key`, `If-Match` | 30/min |
| `DELETE /watchlists/{id}/items/{itemId}` | Owner | `If-Match` → `204` | `404`, `412` | idempotent | 30/min |
| `POST /watchlists/{id}/reorder` | Owner | ordered item/rank operations + base version | `400`, `409 ORDER_CONFLICT`, `412` | `Idempotency-Key`; returns diff/current ETag | 20/min |
| `POST /watchlists/{id}/imports` | Owner | newline/CSV tickers → resolution preview | `400`, `413`, `422` | `Idempotency-Key`; no commit until confirm | 10/min |
| `POST /watchlists/{id}/views` | Owner | validated columns/filter/sort AST | `400`, `422 field unavailable` | idempotent key | 20/min |
| `POST /screens/evaluate` | User/P1 | versioned universe+filter AST+columns → bounded results | `400`, `403`, `422 too broad`, `429` | cursor; short cache query hash+cutoff | 15/min |

Conflict response includes current version and safe operation summary, not another user's data.

## Valuation endpoints

| Method/path | Auth | Request → response | Errors | Idempotency/page/cache | Suggested limit |
|---|---|---|---|---|---|
| `GET /instruments/{id}/valuation/applicability?asOf=` | User | cutoff → eligible models, failures, data recency | `404`, `422` | cache input versions | 30/min |
| `POST /instruments/{id}/valuation/runs` | User + usage | model version, cutoff, scenarios/overrides → immutable run | `400`, `403`, `422 NOT_APPLICABLE/INSUFFICIENT_DATA`, `429` | `Idempotency-Key`; dedupe input hash | 10/min |
| `GET /valuation/runs/{runId}` | Owner/public-default visibility | — → run, ranges, sensitivities, assumptions, provenance | `404`, `409 processing` | immutable cache by run ID | 60/min |
| `POST /instruments/{id}/valuation/scenarios` | User | name, model, typed assumptions → saved set/run | `400`, `422` | idempotency key; private | 10/min |
| `DELETE /valuation/scenarios/{id}` | Owner | — → `204` | `404` | soft delete | 10/min |

### Valuation run response excerpt

```json
{
  "data": {
    "runId": "0199...",
    "instrumentId": "0199...",
    "asOf": "2026-09-26T20:00:00Z",
    "model": { "code": "FCFF_MULTI_STAGE", "version": "2.1.0" },
    "applicability": { "status": "APPLICABLE_WITH_LIMITATIONS", "reasons": ["Positive normalized FCFF in 4 of 5 years"] },
    "marketPrice": { "amount": "101.24", "currency": "USD", "provenanceRef": "p-market" },
    "range": { "low": "82.00", "central": "104.00", "high": "131.00", "currency": "USD", "horizonYears": 5 },
    "discountPremium": { "low": "-18.999", "central": "2.726", "high": "29.395", "unit": "PERCENT" },
    "scenarios": [
      { "name": "BEAR", "perShare": "82.00", "assumptions": { "wacc": "0.105", "terminalGrowth": "0.020" } },
      { "name": "BASE", "perShare": "104.00", "assumptions": { "wacc": "0.095", "terminalGrowth": "0.025" } },
      { "name": "BULL", "perShare": "131.00", "assumptions": { "wacc": "0.085", "terminalGrowth": "0.030" } }
    ],
    "limitations": ["Terminal value is 67% of enterprise value", "Model does not include analyst targets"],
    "inputProvenanceRefs": ["p-revenue", "p-margin", "p-debt", "p-cash", "p-shares", "p-market"]
  }
}
```

## Portfolio endpoints

| Method/path | Auth | Request → response | Errors | Idempotency/page/cache | Suggested limit |
|---|---|---|---|---|---|
| `GET /portfolios?cursor=` | User | — → summaries | `401` | cursor; private | 60/min |
| `POST /portfolios` | User + plan | name/base currency/method/benchmark → portfolio | `400`, `409`, `422 LIMIT_REACHED` | idempotency key; ETag | 10/min |
| `GET /portfolios/{id}` | Owner | cutoff → summary/quality/reconciliation | `404` | private; ETag input high-watermark | 60/min |
| `POST /portfolios/{id}/transactions` | Owner | immutable typed transaction → posted effects | `400`, `409`, `422 accounting/instrument` | idempotency key required; ETag | 30/min |
| `POST /portfolios/{id}/transactions/{txId}/corrections` | Owner | reversal/replacement + reason | `400`, `404`, `409 closed period` | idempotency key; never PATCH posted tx | 10/min |
| `GET /portfolios/{id}/positions?asOf=&cursor=` | Owner | cutoff → positions/marks/FX/quality | `400`, `404` | keyset; private; cache minutes | 60/min |
| `GET /portfolios/{id}/performance?from=&to=&frequency=` | Owner | bounded period → TWR/MWR/benchmark/FX/drawdown | `400`, `404`, `422 insufficient history` | cache input hash; cursor for points | 30/min |
| `GET /portfolios/{id}/risk?asOf=&window=` | Owner | cutoff/window → exposures/risk/coverage | `400`, `422` | cache model/input hash | 30/min |
| `POST /portfolios/{id}/imports` | Owner | multipart CSV + locale hints → import job | `400`, `413`, `415`, `422 unsafe file` | idempotency key; returns job URL | 5/hour |
| `GET /portfolio-imports/{jobId}` | Owner | — → stage/status/totals/errors | `404` | no-store; SSE job update | 120/min while active |
| `PUT /portfolio-imports/{jobId}/mapping` | Owner | source→canonical mapping + formats | `400`, `409 stage`, `422` | `If-Match`; revalidates | 30/min |
| `POST /portfolio-imports/{jobId}/validate` | Owner | exclusions/resolutions → validation report | `409`, `422` | idempotency key; async if large | 20/min |
| `POST /portfolio-imports/{jobId}/commit` | Owner + reauth for high impact optional | expected reconciliation + `If-Match` → commit result | `409`, `412`, `422 NOT_RECONCILED` | idempotency key mandatory | 5/hour |

### Import status example

```json
{
  "data": {
    "jobId": "0199...",
    "status": "READY_FOR_COMMIT",
    "file": { "sha256": "...", "rows": 812, "expiresAt": "2026-10-11T12:00:00Z" },
    "assumptions": { "dateFormat": "DD/MM/YYYY", "decimalSeparator": ".", "defaultCurrency": "USD", "timeZone": "Asia/Kolkata" },
    "counts": { "valid": 798, "warning": 12, "excluded": 2, "error": 0, "unresolvedInstrument": 0, "duplicate": 3 },
    "reconciliation": {
      "status": "WITHIN_TOLERANCE",
      "positionDeltaCount": 0,
      "cashDelta": { "amount": "0.01", "currency": "USD" },
      "tolerance": { "amount": "0.02", "currency": "USD" }
    },
    "limitations": ["Imported costs are not tax-basis certified"]
  }
}
```

## Alert and notification endpoints

| Method/path | Auth | Request → response | Errors | Idempotency/page/cache | Suggested limit |
|---|---|---|---|---|---|
| `GET /alerts?status=&cursor=` | User | filters → rules/status/latest evaluation | `400` | cursor; private | 60/min |
| `POST /alerts` | User + data/channel entitlement | subject, predicate/version/config, schedule, source/latency, channels → rule + preview | `400`, `403`, `422 LIMIT/UNSUPPORTED`, `429` | idempotency key; ETag | 30/min |
| `PATCH /alerts/{id}` | Owner | editable fields + `If-Match` → rule | `404`, `412`, `428`, `422` | idempotent; state reconciliation | 30/min |
| `POST /alerts/{id}/test` | Owner | optional safe sample/current → evaluation preview, no delivery | `404`, `422` | no business effect; audited | 10/min |
| `GET /alerts/{id}/evaluations?cursor=` | Owner | — → evaluated inputs/results/reasons | `404` | keyset; private | 60/min |
| `GET /notifications?state=&cursor=` | User | — → in-app items | `400` | keyset; private | 120/min |
| `POST /notifications/read` | User | item IDs/all-before → counts | `400` | idempotency key | 60/min |
| `GET /deliveries?cursor=` | User | visible delivery history/status | `400` | keyset; provider internals redacted | 30/min |
| `POST /email/unsubscribe` | Signed token, no session | purpose/channel token → result | `400`, `410` | idempotent; token purpose/expiry | 20/min/IP |

### Create price alert example

```json
{
  "subject": { "type": "INSTRUMENT", "id": "0199..." },
  "predicate": { "type": "PRICE_CROSS_ABOVE", "version": "1", "threshold": { "amount": "110.00", "currency": "USD" } },
  "dataRequirement": { "latencyClass": "DELAYED_15M", "sessionScope": ["REGULAR"] },
  "delivery": { "mode": "IMMEDIATE", "channels": ["IN_APP", "EMAIL"], "cooldown": "PT6H" },
  "timeZone": "Asia/Kolkata"
}
```

Response preview must state that a delayed feed can trigger after the market first crossed the threshold.

## AI research endpoints

| Method/path | Auth | Request → response | Errors | Idempotency/page/cache | Suggested limit |
|---|---|---|---|---|---|
| `POST /conversations` | User + AI entitlement | explicit ticker/watchlist/portfolio scope, cutoff, corpus → conversation | `403`, `422 scope/corpus` | idempotency key | plan-defined |
| `GET /conversations?cursor=` | User | — → safe summaries | `401` | cursor; private | 30/min |
| `GET /conversations/{id}` | Owner | cursor → messages/tool/citation summaries | `404` | private no-store or short; cursor | 60/min |
| `POST /conversations/{id}/messages` | Owner + AI usage | question, cutoff override? → async/stream answer job | `400`, `403`, `409 busy`, `422 unsupported`, `429 budget` | idempotency key; SSE progress; cancel token | plan + burst cap |
| `POST /conversations/{id}/cancel` | Owner | active response ID → state | `404`, `409 complete` | idempotent | 10/min |
| `DELETE /conversations/{id}` | Owner | — → `204` | `404` | soft then purge; idempotent | 10/min |

### Cited answer example

```json
{
  "data": {
    "messageId": "0199...",
    "status": "COMPLETED_WITH_LIMITATIONS",
    "asOfCutoff": "2026-09-27T12:00:00Z",
    "answer": "Revenue for the reported period increased, while the operating-margin calculation declined under the platform's standardized formula.",
    "claims": [
      {
        "type": "REPORTED_FACT",
        "text": "Revenue for the reported period increased.",
        "citations": [{ "citationId": "c1", "documentId": "0199...", "form": "10-Q", "filedAt": "2026-08-02", "periodEnd": "2026-06-30", "section": "Financial Statements", "locator": { "page": 8, "chunkId": "0199..." }, "sourceUrl": "https://www.sec.gov/Archives/..." }]
      },
      {
        "type": "CALCULATED",
        "text": "The standardized operating-margin calculation declined.",
        "toolCallId": "t1",
        "citations": [{ "citationId": "c2", "documentId": "0199...", "locator": { "page": 8, "chunkId": "0199..." } }]
      }
    ],
    "limitations": ["Company-defined non-GAAP margin was not used"],
    "model": { "provider": "approved-llm", "modelVersion": "contracted-model-version", "promptPolicyVersion": "rag-policy/1.2" }
  }
}
```

## Admin/operations endpoints

Admin APIs require MFA, privileged role, reason header, immutable audit and separate rate limits. They never expose provider secrets or unrestricted user content.

| Method/path | Auth | Purpose | Safety |
|---|---|---|---|
| `GET /admin/providers/health` | Ops | Endpoint/feed freshness, rate/circuit/cursor/queue state | Aggregated; contract info restricted |
| `GET /admin/data-incidents?cursor=` | Ops/compliance | Quality incidents and affected ranges | Scoped roles; cursor/export audited |
| `POST /admin/data-incidents/{id}/replay` | Ops + approval | Dry-run then bounded replay batch | Idempotency, reason, max range, kill switch |
| `GET /admin/dlqs` | Ops | Counts/age/classes, redacted samples | No raw sensitive payload |
| `POST /admin/dlqs/{queue}/redrive` | Ops + approval | Bounded selected redrive | Dry-run, schema compatibility, replay batch ID |
| `GET /admin/audit` | Compliance | Authorized audit search | Purpose-bound, exported file encrypted/expiring |
| `PUT /admin/feature-flags/{key}` | Release manager | Versioned flag/kill switch | `If-Match`, reason, two-person rule for critical flags |

## Error contract

```json
{
  "type": "https://docs.example.invalid/problems/entitlement-required",
  "title": "Data entitlement required",
  "status": 403,
  "code": "ENTITLEMENT_REQUIRED",
  "detail": "This data product is not available under the current entitlement.",
  "instance": "/api/v1/instruments/0199.../estimates",
  "traceId": "8b7...",
  "retryable": false,
  "requiredEntitlement": "estimates.us.consensus.display"
}
```

Do not leak provider endpoints, SQL, stack traces, account existence or another user's IDs in errors.

## Pagination and cache semantics

- Cursors are opaque, signed, query-bound and expire. They encode stable sort value + ID + PIT cutoff, not SQL offsets.
- Feeds default newest-first. A request using a cursor keeps the original cutoff so new inserts do not duplicate/skip existing pagination.
- `Cache-Control: private` for user/entitlement-specific responses. Shared caching requires a proven complete cache key and contract permission.
- ETag is a content/source/input version, not generated time. `304` preserves client knowledge of original data as-of.
- `stale-if-error` is allowed only when the response still includes correct original provenance/quality and the API adds a current warning.

## Event envelope

```json
{
  "eventId": "0199c000-0000-7000-8000-000000000001",
  "eventType": "market.quote-updated",
  "eventVersion": 1,
  "aggregateType": "QuoteSnapshot",
  "aggregateId": "0199...",
  "aggregateVersion": 4812,
  "occurredAt": "2026-09-27T11:59:57Z",
  "recordedAt": "2026-09-27T11:59:58.102Z",
  "producer": "ingestion/market-primary@2026.09.27.1",
  "partitionKey": "instrument:0199...",
  "correlationId": "0199...",
  "causationId": "provider-record-or-prior-event",
  "idempotencyKey": "market-primary:feed:sequence-or-natural-key",
  "dataClassification": "LICENSED_MARKET_DATA",
  "traceparent": "00-...",
  "payload": {}
}
```

Rules:

- `eventType` meaning is immutable within `eventVersion`. Additive optional fields may stay same version; required/removal/semantic change increments version.
- Producers support current and previous major event version through a measured migration window. Schema registry CI rejects incompatible changes.
- Consumers ignore unknown additive fields and declare accepted versions. Unknown major versions go to compatibility DLQ, not silent discard.
- `occurredAt` is domain/source time; `recordedAt` is platform persistence time.
- Ordering is guaranteed only when explicitly routed by `partitionKey` through a FIFO group. Standard-queue consumers use aggregate version/event time/watermarks.
- Delivery is at least once. Unique effect keys provide exactly-once **business effects** where needed.

## Required event catalog

| Event | Key payload fields | Ordering/idempotency | Consumers/failure behavior |
|---|---|---|---|
| `market.quote-updated.v1` | instrument/listing, provider, sequence, price fields, session, source/received times, latency/quality, provenance ref | Natural provider event key; later sequence/source time wins latest; duplicates retained only once | SSE projector, alert evaluator, portfolio marker; coalesce UI, never block ingestion on slow consumer |
| `document.filing-ingested.v1` | instrument/CIK, document/version/accession, form, filed/period dates, object hash, parse/index status, rights | Unique source+accession+document hash; correction references prior version | document parser/indexer, alerts, RAG corpus; partial parse emits failure, not ready event |
| `news.clustered.v1` | cluster/version, representative, member IDs, first/latest published, algorithm, affected instruments | Unique cluster algorithm+member set hash; cluster changes versioned | ticker feeds, event extraction, alerts; re-cluster updates read model without duplicate alert unless material policy says so |
| `news.sentiment-updated.v1` | article/cluster, instrument, task, probabilities/confidence, evidence refs, model/version | Unique target+content hash+model+task | news read model/P1 alert; model rerun is new assessment, not overwrite |
| `portfolio.corporate-action-applied.v1` | portfolio/account, action/version, effective date, created/reversed transaction IDs, reconciliation status, method | FIFO by portfolio; unique portfolio+action version+method | position/performance rebuild, audit; ambiguity pauses portfolio workflow and opens exception |
| `valuation.recomputed.v1` | instrument, run/model version, cutoff, input/assumption hashes, scenario range, applicability, quality | Unique run/input hash; no assumed order across models | read model, valuation alerts, AI tool cache invalidation; rejected applicability has separate status/reason |
| `alert.triggered.v1` | rule/evaluation, user, subject, predicate/version, observed values/provenance, trigger time, delivery mode | Unique rule+trigger event+predicate; rule version/order watermark | notification intent builder; duplicates no-op, preference/entitlement rechecked before delivery |
| `portfolio.synchronized.v1` | portfolio/connector or import, sync run, source cutoff/cursor, counts, reconciliation deltas/status | FIFO by portfolio/connector; unique run/cursor | portfolio recompute, user job state; unresolved deltas show partial and never silently post |
| `provider.degraded.v1` | provider/data product/endpoint, severity, started, freshness lag, affected universe, circuit/status, incident ID | Coalesce by provider/product incident version | status UI, ops alerts, feature fallback; resolution is separate event |

Also expected: `fundamental.restated`, `market.corporate-action-declared/corrected`, `news.event-extracted`, `watchlist.changed`, `entitlement.changed`, `delivery.succeeded/failed`, `research.answer-generated/refused`, and `data-quality.incident-opened/resolved`.

### Corporate-action applied example

```json
{
  "eventId": "0199...",
  "eventType": "portfolio.corporate-action-applied",
  "eventVersion": 1,
  "aggregateType": "Portfolio",
  "aggregateId": "0199-portfolio",
  "aggregateVersion": 208,
  "occurredAt": "2026-09-15T13:30:00Z",
  "recordedAt": "2026-09-27T12:04:00Z",
  "partitionKey": "portfolio:0199-portfolio",
  "idempotencyKey": "0199-portfolio:source-action-77:version-2:lot-engine-1.4",
  "payload": {
    "portfolioId": "0199-portfolio",
    "corporateActionId": "0199-action",
    "corporateActionVersion": 2,
    "actionType": "SPLIT",
    "effectiveDate": "2026-09-15",
    "methodVersion": "lot-engine/1.4.0",
    "createdTransactionIds": ["0199-generated-tx"],
    "reversedTransactionIds": ["0199-prior-generated-tx"],
    "reconciliationStatus": "BALANCED",
    "sourceProvenanceRef": "p-action"
  }
}
```

## Retry, DLQ and replay

- Consumer classifies errors: validation/permanent → quarantine/DLQ immediately; rate/timeout/dependency → exponential backoff with jitter; code/unknown → limited retry then DLQ.
- Queue visibility exceeds job heartbeat and is extended only by the owning worker. A stuck-job watchdog releases or marks terminal using lease versions.
- Attempt caps and total age differ by business criticality. Notifications stop when event relevance expires; document/portfolio corrections remain replayable longer.
- DLQ record contains safe envelope, error class, consumer/version and first/last failure—not raw secret/document content.
- Replay creates a `replayBatchId`, validates current schema and authorization/rights, supports dry-run/count/range, throttles downstream and records actor/reason.
- Replaying an old fact does not make it current: original `occurredAt`, source as-of and quality remain unchanged.

## Contract acceptance criteria

- OpenAPI/JSON Schema lint and backward compatibility run in CI.
- Consumer-driven contracts cover web client, every event consumer and provider adapter fixtures.
- Authorization contract tests exercise every owner-scoped path with wrong owner, missing entitlement and revoked session.
- Duplicate, reordered, late, corrected and unknown-version events pass deterministic tests.
- Cache tests prove source/as-of does not advance on cached/stale content.
- Rate-limit tests validate user, IP, provider, plan and expensive-operation buckets independently.


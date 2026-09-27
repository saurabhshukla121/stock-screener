# Information Architecture and UX Specification

## Navigation model

Desktop uses a persistent global rail and a contextual workspace header. Mobile uses bottom navigation for the four highest-frequency areas and an overflow menu.

```text
Global
├── Home / Dashboard
├── Discover
│   ├── Movers
│   ├── Sectors
│   ├── Events calendar
│   └── Screens (P1)
├── Watchlists
├── Portfolios
├── Alerts
├── Research conversations
└── Settings / Help / Data status

Ticker workspace
├── Overview
├── Valuation
├── Financials
├── Estimates (licensed/P1)
├── Chart
├── News
├── Events
├── Filings & documents
├── Ownership & insiders (licensed/P1)
├── Peers
└── Ask / AI research (late P0, flag-gated)
```

## Route inventory

Routes use stable internal instrument/portfolio/watchlist IDs; canonical ticker slugs are readable aliases and redirect after symbol changes.

| Route | Auth | Scope | Core content | MVP |
|---|---|---|---|---|
| `/` | Optional | Public/marketing | Product boundary, data/disclosure summary, sign-in | P0 |
| `/app` | Required | User | Personalized dashboard | P0 |
| `/app/search?q=` | Required | Entitled universe | Symbol/name/history search | P0 |
| `/app/discover/movers` | Required | Entitled universe | Gainers, losers, active, unusual volume, methodology | P0 |
| `/app/discover/sectors` | Required | Entitled universe | Sector performance/heatmap and constituents | P0 |
| `/app/calendar` | Required | User/watchlist/portfolio | Earnings, dividends, splits, filings, macro | P0 |
| `/app/screens` | Required | User | Saved deterministic screens | P1 |
| `/app/watchlists` | Required | User | List index, create/import | P0 |
| `/app/watchlists/{id}` | Required + BOLA | User resource | Table, views, related feed/events/alerts | P0 |
| `/app/stocks/{instrumentId}/{slug}` | Required | Entitled instrument | Overview canonical route | P0 |
| `/app/stocks/{id}/{slug}/{tab}` | Required | Entitled feature | Workspace tabs above | P0/P1 by tab |
| `/app/portfolios` | Required | User | Portfolio index and create/import | P0 |
| `/app/portfolios/{id}` | Required + BOLA | User resource | Summary, positions, performance, activity | P0 |
| `/app/portfolios/{id}/import/{jobId}` | Required + BOLA | User resource | Mapping, validation, preview, reconcile | P0 |
| `/app/alerts` | Required | User | Rules, deliveries, digest, failure states | P0 |
| `/app/research` | Required | User | Conversation index and evidence policy | Late P0 |
| `/app/research/{conversationId}` | Required + BOLA | User resource | Messages, tool trace, cited claims | Late P0 |
| `/app/notifications` | Required | User | In-app inbox | P0 |
| `/app/settings/profile` | Required | User | Locale/time zone/currency | P0 |
| `/app/settings/data-notifications` | Required | User | Sources, delay, email, quiet hours, unsubscribe | P0 |
| `/app/settings/privacy-security` | Required | User | Sessions, MFA readiness, consent, export/delete | P0 |
| `/app/settings/plan-usage` | Required | User | Entitlements and metered usage | P0 |
| `/app/data-status` | Required | User | Provider freshness/degraded incidents affecting user | P0 |
| `/admin/data-health` | Admin + reason | Operations | Cursors, staleness, reconciliation, DLQs | P0 internal |
| `/admin/audit` | Privileged + reason | Compliance | Authorized audit search/export | P0 internal |
| `/admin/features` | Privileged | Operations | Flags/kill switches with change audit | P0 internal |

## Page anatomy

### Dashboard

1. Market session banner with exchange, phase, next transition, holiday/early-close reason, and quote latency class.
2. Index/volatility strip with independently labeled source/as-of.
3. Watchlist movers: user-selectable watchlist, last/percent/volume/event badges.
4. Market movers: universe and formula visible; microcaps/illiquidity filtered by declared thresholds.
5. Sector performance heatmap with accessible table equivalent.
6. Upcoming events across watchlists/portfolio with confirmed/estimated state.
7. Personalized news and alerts digest, grouped by ticker and cluster—not repeated syndications.
8. Data-health notice when a source is degraded, stale or partially unavailable.

Dashboard modules load independently. A news outage must not blank the quote/watchlist module; partial state is explicit.

### Watchlist workspace

- Header: name, description, member count/limit, delay/source strip, add/import/view actions.
- Virtualized instrument grid: sticky ticker/name; core selectable columns; sortable only on fields supported by the API.
- Row expansion: latest catalyst/event, provenance and quick actions.
- Secondary tabs: `Companies`, `News & filings`, `Events`, `Alerts`, `History`.
- Optimistic reorder/add/remove uses item/list versions. On conflict, show local/server diff and offer reload/reapply.
- Empty state lets the user search, paste tickers or choose an explicitly labeled example watchlist.

### Stock workspace

Persistent header contains issuer/listing, quote, market phase, delay/source/as-of, watchlist control, alert action and an “evidence/details” drawer. It does not scroll away on desktop.

| Tab | Primary hierarchy | Required visible trust elements |
|---|---|---|
| Overview | Quote/chart → key metrics → performance → profile → news/events → peers | session, price source/delay, metric class, source timestamps |
| Valuation | Applicability → range/scenarios → sensitivity → models/disagreement → assumptions | model/version, inputs/source periods, horizon, confidence/limitations |
| Financials | Period controls → statement → growth/common-size → fact detail | standardized/as-reported toggle, units/currency, filed/restated dates |
| Estimates | Consensus range → revisions → surprises → forward multiples | provider license/attribution, contributor count, update cadence |
| Chart | Interval → OHLCV → actions/events/valuation layers | bar source, adjusted/unadjusted, session coverage, missing intervals |
| News | Cluster list → detail/evidence → filters | original/canonical URLs, source quality, tone vs impact, confidence |
| Events | Calendar/timeline → event detail | confirmed/estimated, source, expected relevance—not guaranteed impact |
| Filings | Document list → viewer → section/chunk link | accession/document ID, filed/period date, parse status, source URL |
| Peers | Logic/exclusions → comparison table → user-adjusted set | peer method/version and data completeness |
| Ask | Question → answer with typed claims → citations/tool trace | cutoff, sources, model version, limitations/refusal |

### Portfolio workspace

- Summary: total value by native/base/display currency, daily/total change, data as-of, last reconciliation.
- Tabs: `Positions`, `Performance`, `Allocation & risk`, `Transactions`, `Income`, `Events`, `Research`, `Settings`.
- Persistent banner: informational estimate, source currency/FX date, broker/tax divergence warning.
- Each return chart names cash-flow treatment, benchmark, interval, inception cutoff and corporate-action status.
- Red flags are objective conditions (“position is 27% of marked value”), not recommended trades.

## Desktop hierarchy

At ≥1280 px:

- 224–256 px collapsible global rail.
- Main content uses 12-column grid, maximum readable widths for prose and full available width for tables.
- Ticker/portfolio context header remains sticky below application header.
- Right evidence drawer is optional and resizable; it never covers keyboard focus.
- Tables pin identity columns, permit density toggle and preserve user column state per saved view.

At 768–1279 px:

- Collapsed icon rail or drawer.
- Two-column summary layouts become one primary column plus collapsible secondary panels.
- Wide tables preserve horizontal containment with pinned identity column and visible scroll cue.

## Mobile hierarchy

At <768 px:

- Bottom tabs: Home, Watchlists, Portfolios, Alerts; search is a persistent top action; more menu contains Discover, Research and Settings.
- Ticker header shows symbol, current/delayed price, phase and freshness; secondary metadata opens an evidence sheet.
- Workspace tabs use an accessible horizontally scrollable tablist and retain deep links.
- Financial tables default to one metric and selected periods; user may switch columns or open a full-screen table.
- Heatmap always has a ranked-list alternative. Charts have concise textual summaries and data-table access.
- Create/edit flows use full-screen steps; no tiny modal containing complex mapping or assumptions.

## Cross-cutting component vocabulary

- `ProvenanceStrip`: classification, source, as-of, delay, quality and methodology link.
- `DataStatusBadge`: fresh/stale/partial/conflicted/corrected/unavailable with icon + text.
- `MarketPhase`: exchange phase and next transition.
- `EvidenceDrawer`: fact lineage, calculation formula, input versions, source link.
- `EntitlementGate`: explains unavailable data without implying a technical error.
- `PartialPanel`: renders successful subresources plus named failures/retry.
- `ScenarioEditor`: typed valuation assumptions, units, validation, defaults and reset.
- `CitationAnchor`: document title/form, filed/period date, section, page/chunk, exact source open.
- `MethodologyPanel`: universe, formula, filters, cadence and version.
- `ReconciliationSummary`: expected/imported/accepted/rejected/unresolved totals and tolerances.

## State model

Every data-bearing component supports:

| State | Presentation | User action |
|---|---|---|
| Initial loading | Skeleton matching final geometry; no fabricated values | Wait/cancel navigation |
| Background refresh | Existing data retained with subtle refresh state | Continue using; inspect as-of |
| Empty | Explain whether no data, no configuration, or no eligible records | Contextual setup action |
| Delayed | Delay label at value/section | Learn why; upgrade only if an entitlement exists |
| Stale | Last good data retained, amber/explicit timestamp and cause | Retry; open data status |
| Partial | Successful subsections render; named missing source | Retry failed segment |
| Conflicted | Selected value plus source disagreement marker | Inspect comparison/method |
| Corrected/restated | Current value plus prior-version indicator | View change history |
| Entitlement-limited | Explain plan/source limitation and allowed alternative | View plan/usage |
| Authorization denied | Generic resource-not-found for cross-user objects; audit internally | Return safely |
| Validation error | Field/row-specific and summary; input preserved | Correct/re-upload |
| Provider outage | Known incident, affected data/cutoff, fallback state | Use last good data |
| Terminal failure | Stable error ID, no raw provider/stack details | Retry later/contact support |

## Primary journeys

### Add a stock and create an alert

1. Global search returns current/historical symbol matches and listing state.
2. User selects stable instrument; quick action chooses/creates watchlist.
3. Optimistic item appears with “syncing”; server validates entitlement and duplicate invariant.
4. User selects `Create alert`, predicate, threshold, session scope, cadence, channels, time zone/quiet hours.
5. Preview explains data source/delay and when evaluation can occur.
6. Idempotent submit returns active rule and initial evaluation state; audit history is viewable.

### Analyze a ticker and inspect valuation assumptions

1. User opens overview and sees quote/session/provenance.
2. Valuation tab first runs applicability checks and data-recency checks.
3. Bear/base/bull range and model disagreement appear before any point estimate.
4. User opens an assumption; evidence drawer shows formula, units, source fact/period and default rationale.
5. Editing WACC/growth/margin updates deterministic preview, not persisted until saved as a named scenario.
6. User can create an objective scenario-price or overvaluation-zone alert; copy avoids trading instruction.

### Ask a filing-grounded question

1. User opens ticker-scoped `Ask`, selects “as of” (default now), and sees allowed corpus.
2. System classifies request; numeric needs invoke structured tools, narrative needs hybrid retrieval.
3. Answer labels claim types and attaches citations at sentence/claim granularity.
4. Citation opens viewer at exact filing, section/page/chunk, with query evidence highlighted when licensed.
5. Missing/contradictory evidence yields a qualified response and suggested evidence-seeking follow-up.

### Understand why a watched stock moved

1. Watchlist row marks a statistically/materially defined move and related event clusters.
2. “Explain move” opens time-ordered evidence: company, sector, macro, technical/flow, optional approved social.
3. Each factor shows timing, relevance, direction, horizon, magnitude bucket, uncertainty and source.
4. Page says “likely contributor,” shows competing explanations, and never claims proven causation.

### View upcoming watchlist events

1. Calendar defaults to all watchlists with list/ticker/type filters.
2. Confirmed and estimated dates are visually/textually distinct.
3. User opens event evidence, adds a reminder/alert and selects digest/immediate delivery.
4. Date corrections update event versions and cause reminder reconciliation, not duplicate delivery.

### Import and reconcile portfolio CSV

```mermaid
flowchart LR
    U[Upload] --> S[Safe scan + detect]
    S --> M[Map columns]
    M --> V[Validate rows]
    V --> R[Resolve instruments/currency]
    R --> P[Preview ledger effects]
    P --> C{Reconciles?}
    C -->|No| E[Fix/exclude/export errors]
    E --> V
    C -->|Yes| I[Idempotent commit]
    I --> Q[Reconciliation report]
```

The user always sees row counts, duplicates, unresolved symbols, cash/quantity deltas, selected date/number formats and currency assumptions before commit.

### Investigate a portfolio red flag

1. Portfolio risk panel shows objective threshold breach with calculation/as-of.
2. User drills into contributing positions, market/FX effects, correlations and related events.
3. User defines their own monitor (concentration above X, drawdown below Y, thesis condition).
4. System previews cadence/data dependency and saves an auditable condition—never a personalized trade action.

## Accessibility and content rules

- WCAG 2.2 AA; automated checks are necessary but manual keyboard, screen-reader, zoom/reflow and contrast reviews are release gates.
- All charts have title, time range, units, source/as-of, keyboard-accessible series toggle, non-color encoding and textual/table equivalent.
- Changes are announced through controlled ARIA live regions; rapid quotes are throttled so screen readers are not flooded.
- Focus returns predictably after drawers/modals; virtualized tables preserve keyboard position and headers.
- Dates show exchange/user zone when relevant; underlying ISO timestamp is available. Avoid ambiguous numeric dates.
- Use “increase/decrease,” not green/red alone. Use “data unavailable,” not zero or dash when zero is a valid value.
- AI text is labeled; uncertainty language is specific (“two of three current sources disagree”) rather than vague.

## UX acceptance gates

- All P0 journeys pass at 360, 768, 1280 and 1600 px without lost actions or inaccessible data.
- A keyboard-only user completes search → watchlist → alert, valuation assumption inspection, citation opening and CSV error correction.
- Provenance/freshness comprehension study: ≥90% of test users correctly identify source class and delay on representative screens.
- No destructive import, account deletion, alert bulk action or assumption reset occurs without preview/confirmation and recovery where feasible.
- Core dashboard and ticker overview retain usable partial content during independent provider failures.


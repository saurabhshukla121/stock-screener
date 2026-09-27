# Data Providers and Licensing Strategy

## Decision posture

**No production provider is selected by this plan.** Public documentation can validate API shape and evaluation feasibility; it cannot grant customer-facing display, redistribution, derived-data, alerting, model-training/RAG, retention, geography or exchange rights. Procurement must obtain written schedules for the exact product.

Recommended RFP strategy:

- Contract a **primary market/reference provider** with delayed consolidated or appropriately entitled coverage, corporate actions, symbol history and customer display rights.
- Contract a **primary fundamentals/estimates provider** only for fields whose quality and rights justify cost; keep SEC EDGAR/XBRL as authoritative filing evidence, not an assumed normalized-data replacement.
- Contract a **licensed news/event provider** separately. Do not assume quote vendors grant article-body or AI-summary rights.
- Add transcripts/analyst/ownership only after separate rights and ROI approval.
- Build adapter contracts and provider conformance tests from day one, but do not promise seamless automatic failover across incompatible sources.

## Status legend

- **V — Verified-public:** first-party public page inspected on 2026-09-27.
- **C — Commercial-confirmation:** must be stated in signed order form/data schedule.
- **U — Unverified:** not established by inspected public material.
- A public self-serve price is an evaluation reference only; user-facing/commercial price is **C** unless explicitly contracted.

## Capability matrix

### Quotes, trades, aggregates and reference data

| Candidate | Publicly verified capability | Public limits/pricing signal | Customer display/redistribution | Role assessment |
|---|---|---|---|---|
| Massive (formerly Polygon branding on some legal material) | **V:** REST, WebSocket and flat files; U.S. stock trades, quotes, aggregates, reference/corporate actions; docs describe active/delisted lookup. [Docs](https://www.massive.com/docs), [stocks overview](https://massive.com/docs/rest/stocks/overview) | **V:** public individual tiers show delayed and real-time differences; public business page advertises customer-facing licensing. Exact production feed, history and rate terms **C**. [Stocks](https://www.massive.com/stocks) | **C:** market-data terms can restrict third-party display/derived works; exact business schedule and exchange fees required. [Market-data terms](https://massive.com/terms/market_data_terms.pdf) | **Primary shortlist.** Strong technical fit; legal entity/product naming and rights schedule must be reconciled in diligence. |
| Alpaca Market Data | **V:** IEX, SIP and 15-minute-delayed SIP feed identifiers; REST and WebSocket; free IEX vs paid consolidated distinctions. [Real-time docs](https://docs.alpaca.markets/us/docs/real-time-stock-pricing-data), [FAQ](https://docs.alpaca.markets/us/docs/market-data-faq) | **V:** public individual plan comparison shows free IEX/limited symbols and paid all-exchange access; broker-partner tiers differ. [About Market Data](https://docs.alpaca.markets/us/docs/about-market-data-api) | **C:** multi-user display, non-professional/professional subscriber handling, derived data, alerts and redistribution | **Primary/secondary shortlist.** Good feed semantics and sandbox; do not confuse a personal trading subscription with SaaS rights. |
| Twelve Data | **V:** REST/WebSocket, instrument catalog, identifiers and multi-market coverage. [Docs](https://twelvedata.com/docs) | **V:** public individual tiers are explicitly personal/internal/non-commercial and use API/WS credits. [Pricing](https://twelvedata.com/pricing) | **C:** enterprise external display, U.S. exchange entitlements, attribution, derived data and concurrency | **Secondary shortlist** for controlled-universe/EOD or fallback evaluation. Credit economics need target-load replay. |
| Tiingo | **V:** EOD/IEX/consolidated beta endpoints, news and fundamentals; stable `permaTicker` concept. [General docs](https://www.tiingo.com/documentation/general), [realtime](https://www.tiingo.com/documentation/equity-realtime-stock-data) | **V:** commercial accounts described as internal use; redistribution requires contact. | **C:** redistribution explicitly separate, plus beta suitability and exchange-derived metric rights | **Secondary/EOD and research candidate.** Stable ID and fundamentals reconciliation are attractive; production real-time claims require diligence. |
| Finnhub | **V:** REST, one-key WebSocket trade stream, fundamentals, estimates and alternative datasets are publicly described. [WebSocket docs](https://finnhub.io/docs/api/websocket-trades), [product](https://api.finnhub.io/) | **V:** public WebSocket docs state one connection/key and 30 calls/sec ceiling in addition to plan limits; exact plan coverage **C** | **C:** real-time exchange source, display, redistribution, derived analytics, retention and SLA | **Evaluation candidate**, not recommended as primary until field-level provenance and rights pass tests. |

**Recommendation:** RFP Massive and Alpaca for a delayed consolidated/customer-display MVP, with Twelve Data/Tiingo as technical and commercial comparators. Require a sample week including market open, extended hours, halts, corrections, symbol changes, splits and delistings. Select on rights + normalized total cost + data-quality results, not endpoint count.

### Fundamentals, estimates, targets, ownership, insiders and actions

| Candidate | Publicly verified capability | Known caveat | Rights/status | Role assessment |
|---|---|---|---|---|
| SEC EDGAR/XBRL | **V:** unauthenticated submissions and extracted XBRL APIs; 10-K/10-Q/8-K/20-F/40-F/6-K variants. [SEC APIs](https://www.sec.gov/search-filings/edgar-application-programming-interfaces) | Company facts are issuer-tagged reported data, not a complete standardized estimate/peer product; amendments/restatements need versioning. Fair access currently says no more than 10 requests/sec and requires identified automation. [Developer resources](https://www.sec.gov/about/developer-resources) | **V** public access; document copyright/exhibit use, fair access and attribution still reviewed | **Authoritative primary for filings/reported evidence.** Build direct, polite, cached ingestion. |
| Intrinio | **V:** public description includes standardized and as-reported U.S. fundamentals, company metadata, news, insider/ownership and market data. [Access methods](https://intrinio.com/access-methods) | Exact endpoint bundle, latency, estimates/target contributor coverage and history not established by general page | **C:** display/derived/AI rights, field coverage, quotas, redistribution, SLA and price | **Primary fundamentals RFP candidate.** Ask for field dictionary, source hierarchy and restatement SLA. |
| Financial Modeling Prep | **V:** public docs show statements, profiles, quotes, news and many endpoints. Public pricing lists history/rate tiers and explicitly says display/redistribution needs a Data Display and Licensing Agreement. [Docs](https://site.financialmodelingprep.com/developer/docs), [pricing](https://site.financialmodelingprep.com/developer/docs/pricing) | Individual advertised “real-time” does not establish exchange/customer-display rights. Normalization methodology, estimates contributor set and corrections need validation. | **C** for any user-facing deployment | **Commercial comparator/secondary candidate.** Attractive evaluation economics; never ship on a personal plan. |
| Tiingo fundamentals | **V:** normalized U.S./ADR statements and daily metrics; public docs say 5,500+ equities, >20 years and typical 12–24h post-SEC update; stable permaTicker. [Fundamentals](https://www.tiingo.com/documentation/fundamentals) | Third-party fundamentals provider; estimates/analyst targets not evidenced here | **C** redistribution; public docs describe add-on/evaluation | **Secondary fundamentals candidate**, especially for price/fundamental history testing. |
| Finnhub | **V:** public product page advertises statements, estimates, surprises, analyst targets/upgrades and ownership-related datasets. [Product](https://api.finnhub.io/) | Coverage, contributors, timestamps, restatements and customer display are not verified at field level | **C** | **Estimates/analyst RFP candidate**, subject to sample completeness and license. |

**Recommendation:** Direct SEC ingestion plus one licensed standardized provider. Do not merge provider and SEC values by overwriting. Store both with lineage, create a reviewed precedence mapping, and surface conflicts. Estimates, targets, ownership and insiders are optional P1 data products with independent entitlements.

### Company/market news and event intelligence

| Candidate | Publicly verified capability | Key commercial questions | Role assessment |
|---|---|---|---|
| Benzinga APIs | **V:** public docs describe news, market/company data, calendars, analyst signals, SEC filings and update cursors. [Docs](https://docs.benzinga.com/home), [API product](https://www.benzinga.com/apis/) | Headline/snippet/body rights; canonical URL; syndication; historical backfill; AI summarization/embedding; evidence snippets; corrections/deletions; attribution; per-user display | **Primary news/events RFP candidate.** Structured calendars and analyst data can reduce adapters, but rights stay dataset-specific. |
| Tiingo News | **V:** ticker/tagged news endpoint, crawl/publication timestamps, bulk access for institutional clients; public page claims typical daily volume. [News docs](https://www.tiingo.com/documentation/news) | Source-by-source redistribution, body retention, link-out, AI derivative rights, takedowns, source quality | **Secondary candidate** for breadth/dedup testing. Crawler-derived timestamps must be distinguished from publication time. |
| FMP News | **V:** public endpoints for general, stock, press-release and article feeds. [API docs](https://site.financialmodelingprep.com/developer/docs) | Same display agreement plus original-publisher rights, body/snippet fields, corrections and AI use | **Commercial comparator**, not primary without publisher/right detail. |
| Intrinio/Finnhub | **V at product level** for news/alternative data | Article fields, publisher roster, rights and event taxonomy **C/U** | **Bundling comparator.** A bundle is useful only if rights and quality equal dedicated feeds. |

**Recommendation:** Benzinga and Tiingo commercial evaluation. Run a two-week labeled sample measuring coverage, median/95th lag, duplicate-cluster precision/recall, ticker-link precision, correction/deletion handling, paywalled-source behavior and rights per returned field.

### Earnings calendars and transcripts

| Candidate | Publicly verified capability | Rights/status | Role assessment |
|---|---|---|---|
| Quartr API | **V:** public product page lists live audio/real-time transcripts, historical audio/transcripts, filings/reports, presentations and summaries. [Quartr API](https://quartr.com/products/quartr-api) | **C:** transcript/audio redistribution, AI/RAG, excerpt length, storage, coverage, latency, corrections, price/SLA | **Primary transcript RFP candidate**, P1 unless contract closes early. |
| Benzinga | **V:** public API material describes transcripts and earnings/calendar data. [Guidebook](https://www.benzinga.com/apis/guidebook/) | **C:** source/original rights, AI derivatives, historical coverage, live latency | **Secondary/bundle candidate.** |
| Finnhub/FMP | **V:** public pages advertise earnings data; FMP higher public tiers mention transcripts | **C:** exact company/history/rights/contributor coverage | **Evaluation comparator.** |

For P0, SEC filings, issuer releases and earnings-event metadata are sufficient. Never generate or store transcripts from unlicensed webcast audio.

### Economic calendar and macro series

| Source | Publicly verified capability | Rights/status | Role assessment |
|---|---|---|---|
| FRED/ALFRED | **V:** FRED series/releases/observations; ALFRED real-time periods/vintages support point-in-time data. [API](https://fred.stlouisfed.org/docs/api/fred/), [real-time periods](https://fred.stlouisfed.org/docs/api/fred/realtime_period.html) | **V/C per series:** FRED terms warn third-party series may be copyrighted and require a notice/link to terms. [Terms](https://fred.stlouisfed.org/docs/api/terms_of_use.html) | **Primary macro series source**, with allowlisted series/right metadata and vintages. |
| Calendar vendor (Benzinga or contracted specialist) | **V** Benzinga advertises event calendars | **C:** release schedule, revisions, consensus/actual fields, display and history | **Primary economic-calendar RFP** if P0 calendar needs consensus/actuals. |

Store observation date, release/vintage/available time and later revisions. Backtests/impact factors must query the value known at the analysis cutoff.

### Social data

| Source | Verified position | Decision |
|---|---|---|
| Reddit Data API/commercial data agreement | **V:** commercial use requires a separate agreement; terms restrict retention/use and require termination deletion. Reddit help says retaining deleted content, even de-identified, violates policy. [Data API terms](https://redditinc.com/policies/data-api-terms), [API wiki](https://support.reddithelp.com/hc/en-us/articles/16160319875092-Reddit-Data-API-Wiki) | **Experimental/off.** No scraping. Require written approval, permitted derived-signal/model rights, deletion/compliance feed, retention, allowed communities/fields and audit. |
| Licensed social-data reseller | **U/C:** no candidate selected | RFP only after product/legal approve the experiment; reseller must warrant source rights and downstream deletion. |

### Email and push

| Candidate | Publicly verified capability | Rights/limits | Role |
|---|---|---|---|
| Amazon SES | **V:** managed API/SMTP email; public pay-as-you-go/plan pricing. [SES](https://aws.amazon.com/ses/), [pricing](https://aws.amazon.com/ses/pricing/) | Sending quotas, production access, domain auth, complaints/suppression, region and deliverability setup must be completed | **P0 primary** to reduce vendors in AWS. Consume bounces/complaints and suppress promptly. |
| SendGrid | **V:** Email API product and public plan material | Exact current tier, residency, DPA, suppression/export and SLA **C** | **Secondary contingency** if SES deliverability/operations do not meet SLO. |
| Firebase Cloud Messaging | **V:** web/mobile/device/topic message delivery; FCM listed no-cost on public pricing. [Docs](https://firebase.google.com/docs/cloud-messaging), [pricing](https://firebase.google.com/pricing) | DPA/device identifiers, consent, browser/mobile lifecycle and Apple path **C/design** | **P1 push**, not needed for MVP. |

## Commercial/license checklist

### Cross-candidate verification completeness

This table prevents a technical demo from being mistaken for provider approval. A cell with `V` means only the linked public material above supports the narrow capability; `C` still requires the production contract; `U` means it was not established in this review.

| Candidate/data product | Coverage/API | History depth | Latency/SLA | Stream/cursor/webhook | Sandbox | Public price signal | External display/derived/AI rights |
|---|---|---|---|---|---|---|---|
| Massive market/reference | V | V at public tier level; C exact | V tier labels; C SLA | V REST/WS/files; U webhook | U | V individual/business page; C total | C |
| Alpaca market/reference | V | V public plan | V IEX/SIP/delayed definitions; C partner SLA | V REST/WS and sandbox URL | V technical sandbox | V individual/partner schedule; C total | C |
| Twelve Data market/fundamentals | V | U per required field | V public 99.95% on upper tier; C production | V REST/WS; U webhook/cursor | V trial symbols, not full sandbox | V individual; C enterprise | C |
| Tiingo market/fundamentals/news | V | V fundamentals/public statements; C exact | V typical fundamental cadence; C SLA | V REST, selected WS/bulk; U webhook | V limited evaluation | V limited public; C redistributable | C (public docs explicitly separate redistribution) |
| Finnhub multi-data | V at product/API level | V marketing-level; C field | V real-time claim/rate cap; C source/SLA | V REST/WS; U durable cursor/webhook | U | U/C | C |
| Intrinio fundamentals/market | V at product level | U/C per dataset | U/C | V REST/access methods; other modes C | U/C | C | C |
| FMP fundamentals/news | V | V public tiers; C exact fields | V plan-level “real-time”; C source/SLA | V REST; U webhook/stream for required products | V free evaluation | V individual; C commercial | C (display agreement expressly required) |
| Benzinga news/events/analyst | V | U/C | U/C | V update parameters; C feed/webhook | U/C | C | C by publisher/field/use |
| Quartr transcripts/documents | V product-level | V historical claim; C coverage | V live claim; C measured/SLA | U/C delivery details | U/C | C | C for audio/text/snippet/AI |
| SEC EDGAR/XBRL | V | V public archives/APIs | V fair-access policy, not SLA | V API/RSS/index; no webhook assumed | Not applicable | Public/no key; operating cost only | Public-access policy plus document/exhibit/legal review |
| FRED/ALFRED | V | V series/vintages | U SLA | V REST; no webhook assumed | API key/evaluation | Public/no vendor fee assumed | C per third-party series + required notice |
| Reddit social | V API terms only | C permitted retention | U/C | C approved API/compliance feed | U/C | C commercial agreement | C; default off |
| SES email | V | Not applicable | C account/region deliverability/SLA | V API/SMTP/events | V simulator | V public; C account plan | Service/DPA/email-law review |

No row is “green” for production until every required `C` has a signed answer and the evaluation measures the claimed coverage/latency in the intended environment.

Procurement, engineering and counsel sign a per-dataset checklist:

1. Legal vendor/entity, product/SKU, source exchanges/publishers and subprocessor list.
2. User geography and professional/non-professional classification obligations.
3. Internal, external display, derived, non-display, alerting, export, caching, historical storage and redistribution rights.
4. AI rights: indexing, embeddings, retrieval, summarization, snippets, model input, output display, evaluation storage, vendor training/no-training.
5. Attribution, delay labels, exchange notices, click-through agreements and end-user audit/reporting.
6. Fields/universe/history, corporate-action adjustment, extended-hours coverage, conditions, timestamps and correction semantics.
7. Rate limits, concurrent connections/symbols, message quotas, burst rules, pagination, incremental cursors/webhooks and sandbox.
8. Latency, update cadence, uptime/SLA, support escalation and incident notice.
9. Raw/normalized/derived retention, termination deletion, backups, legal holds and migration/export.
10. Price: base, usage, exchange, per-user, redistribution, environment, overage, egress, support and annual uplift.
11. Security/privacy: DPA, breach notification, encryption, region, subprocessors, audit reports and data subject handling.
12. Termination continuity: wind-down display, last-good retention, derived-data survival and replacement/backfill rights.

No adapter reaches production until the signed rights catalog is encoded as entitlements and retention configuration.

## Provider evaluation scorecard

Score using a rights-safe representative sample, weighted:

| Dimension | Weight | Required evidence |
|---|---:|---|
| Legal rights fit | 25% | Signed answers for all checklist uses |
| Coverage/completeness | 15% | Controlled universe, delisted/symbol history, field-null rates |
| Timeliness/reliability | 15% | Market-open and earnings-burst lag; disconnect/recovery statistics |
| Accuracy/corrections | 15% | Cross-source sample, SEC reconciliation, split/action tests, correction SLA |
| Point-in-time/lineage | 10% | Provider IDs/timestamps, vintage/revision semantics, source transparency |
| API/operations | 8% | Cursors, rate headers, sandbox, schema stability, status/support |
| Total normalized cost | 8% | Pilot/growth/scale scenarios including entitlements/overages |
| Exit/portability | 4% | Export/backfill and termination rights |

Any candidate with an unresolved customer-display, AI, entitlement or termination right fails regardless of total score.

## Primary/secondary data policy

- Store facts with source identity; do not synthesize a false “provider-independent” value.
- Primary selection is per data product and sometimes field/universe—not one platform-wide provider.
- Secondary is used for health comparison and controlled failover only if licensed. Users see source changes.
- No automatic failover for analyst consensus, sentiment or normalized fundamentals where methodologies differ. Mark unavailable or show side-by-side.
- For quote failover, preserve separate series and a discontinuity/source marker. Never claim NBBO/SIP equivalence for single-exchange data.
- Every adapter implements health, rate-limit, cursor, correction, delete/takedown and schema-drift contracts.

## Outage, stale data, corrections and corporate identity

| Condition | Behavior |
|---|---|
| Provider timeout/error | Circuit break endpoint, backoff+jitter, serve last-good with original as-of/stale state, page operations by error budget |
| Rate limit | Respect reset, reduce optional/backfill work, batch, record provider request; never rotate keys to evade limit |
| Schema drift | Quarantine unknown breaking payload, do not advance unsafe cursor, open quality incident |
| Source disagreement | Apply versioned field precedence only where approved; persist alternatives and expose conflict |
| Late correction/restatement | New source version, correction event, lineage-preserving recompute of dependents |
| Symbol change/delisting | Effective-dated mapping; stable instrument route redirects; history stays accessible |
| Merger/spinoff | New instruments/listings and corporate-action graph; portfolio action requires reviewed allocation data |
| Split | Raw and adjusted bars retained/derivable per license; quote/share/fact/lot adjustments version-linked |
| News takedown/delete | Remove restricted body/output as required, tombstone cluster member, invalidate embeddings/summaries and audit |

## INDmoney/INDstocks feasibility spike

### Current public finding

**Verified-public:** The official INDstocks docs inspected expose access-token/TOTP authentication, profile/funds, NSE/BSE instruments/orders and an equity holdings endpoint. The holdings example uses an Indian ISIN and Demat/T1 fields. Docs state tokens expire after 24 hours; TOTP token generation requires MPIN plus a current TOTP, and static IP is required for order placement but not listed read-only endpoints. [Authentication](https://api-docs.indstocks.com/Users/), [portfolio](https://api-docs.indstocks.com/portfolio_funds/), [getting started](https://api-docs.indstocks.com/getting-started/)

**Not verified:** that these APIs cover the separate INDmoney U.S. stock account, expose U.S. holdings/transactions/cash/corporate actions, offer third-party OAuth/delegated read-only consent, or permit a SaaS platform to store/display data. Therefore production integration is **no-go** today.

### Time box and deliverable

Time-box to one product/legal/vendor sprint (maximum two engineering weeks plus vendor response time). Produce a signed feasibility memo, API sandbox trace and data-processing diagram. Do not prototype with a real user password, MPIN, TOTP seed or copied access token.

Questions requiring written INDmoney/INDstocks answer:

- Exact legal entity/account product for U.S. holdings, custodian/ledger model and API scope.
- Official partner program and delegated OAuth/read-only scopes; whether user-generated 24h token/TOTP is permitted for third-party SaaS.
- Holdings **and** complete transaction/cash/dividend/fee/corporate-action history; stable IDs and corrections.
- Consent screen, revocation, KYC linkage, token lifetime/refresh, key rotation, per-user audit and support.
- Static egress IP, mTLS/signing, webhook authenticity, incremental cursor, pagination, rate limits and sandbox.
- Storage, transformation, analytics, display, retention, deletion, data residency, subcontractor and AI restrictions.
- Commercial fees, SLA, incident escalation, certification, penetration-test and branding requirements.

### Decision outcomes

1. **Official read-only OAuth/partner API approved:** build a separately flagged P2 connector using encrypted refresh tokens, least scopes, incremental cursors, reconciliation and revocation webhooks/polling.
2. **No partner API but user export exists:** support user-initiated CSV/statement import using the general portfolio mapping flow.
3. **Neither:** manual transactions/holdings only.

Explicitly prohibited: browser automation, credential scraping, reverse-engineered/private endpoints, password/MPIN/OTP/TOTP-secret storage, order APIs, or asking users to weaken account security.

## Sources and review cadence

Primary public sources in this document were accessed 2026-09-27. Vendor pages and terms change; procurement re-checks them at RFP, contract signature, quarterly product review and renewal. The production rights catalog stores the contract version/effective dates and is reviewed whenever a feature changes data use.

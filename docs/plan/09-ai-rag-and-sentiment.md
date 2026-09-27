# AI, RAG, News Intelligence, Social Signals and Prediction Experiments

## Governing rule

The LLM is a constrained language-and-planning component over authorized evidence and deterministic tools. It is not a source of financial facts, a calculator, a market-data feed, a valuation engine, or a recommendation engine.

No AI feature launches because a demo “looks right.” Launch requires a versioned evaluation set, thresholds, failure-mode review, data-rights approval, cost ceiling, kill switch and rollback.

## Claim taxonomy

Every answer sentence or atomic factual clause is classified:

| Claim type | Allowed source | Presentation |
|---|---|---|
| `REPORTED_FACT` | Exact filing/document fact | Citation to document/version/period/section/page or XBRL context |
| `PROVIDER_FACT` | Licensed external estimate/news/market field | Provider/source/as-of/entitlement attribution |
| `CALCULATED` | Versioned deterministic tool | Tool/formula/input references and cutoff |
| `ESTIMATED` | Explicit provider/platform model | Model/version/range/assumptions/confidence |
| `INTERPRETATION` | LLM synthesis over supported evidence | Nearby citations plus limitations; no conversion to fact |
| `UNSUPPORTED` | No sufficient authorized current evidence | Must be removed, qualified or refused |

The answer validator rejects uncited factual claims and numbers not present in cited/tool evidence. A citation’s existence is insufficient; entailment and temporal fit are evaluated.

## Corpus policy

### P0 allowed corpus

- SEC filing HTML/text and XBRL facts retrieved under fair-access policy.
- Issuer documents (earnings releases/slides) only where source use and storage are approved.
- Licensed provider documents/transcripts only where contracts explicitly permit indexing, embedding, retrieval snippets, model input and output display.
- Platform deterministic financial/valuation tools and provenance-aware data services.

### Excluded by default

- Arbitrary web crawl, paywalled articles, user-uploaded documents, emails, Reddit/social content, broker credentials/statements beyond the explicit portfolio import workflow, and documents whose rights policy does not allow AI use.

Every corpus item carries `rightsPolicyId`, visibility/entitlement, instrument/entity, document type, filed/published/period dates, form/accession, source, language, version/hash, parse state and deletion state.

## Document ingestion and indexing

1. Discover from SEC indexes/RSS/API or licensed manifest, respecting rate and identity policy.
2. Store request/response metadata and immutable bytes only when allowed; validate scheme, host allowlist, DNS/IP, size, MIME and hash.
3. Quarantine and scan. Parse in a sandboxed, no-egress, low-privilege worker with CPU/memory/time/page limits.
4. Prefer structured HTML/XBRL. PDF OCR is fallback and gets lower parse confidence; active content, links and embedded files are not executed.
5. Build hierarchy (document → sections/tables → chunks) preserving page, character, table and XBRL context locators.
6. Chunk semantically within sections, normally 400–900 tokens with small overlap; tables retain header/unit/period context. Never blend separate reporting periods silently.
7. Generate lexical index and embeddings using content hash + embedding version. Index becomes visible atomically only after required chunks/metadata pass quality gates.
8. Revisions/takedowns create new versions or remove visibility; invalidate embeddings, retrieval caches and affected answers as required.

## RAG query flow

```mermaid
sequenceDiagram
    participant U as User
    participant G as Research gateway
    participant P as Policy/authz
    participant T as Query planner
    participant S as Structured tools
    participant R as Hybrid retriever
    participant M as Approved LLM
    participant V as Claim/citation validator

    U->>G: Question + explicit scope + as-of cutoff
    G->>P: Authorize user, scope, corpus, entitlement, budget
    P-->>G: Allowed resources/fields/rights policies
    G->>T: Sanitized question + allowed tool catalog
    T->>T: Classify numeric, factual, comparative, interpretive
    par Exact numeric path
        T->>S: Typed call with instrument/period/cutoff
        S-->>T: Values + formula + provenance
    and Evidence path
        T->>R: Metadata filters + lexical/vector queries
        R->>R: RRF merge, rerank, diversity, temporal/rights filter
        R-->>T: Bounded evidence with exact anchors
    end
    T->>M: System policy + question + tool outputs + untrusted evidence
    M-->>V: Structured answer/claims/citation IDs
    V->>V: Numeric, citation, entailment, temporal and policy checks
    alt passes thresholds
        V-->>G: Answer + claims + citations + limitations
    else repairable once
        V->>M: Bounded correction request
        M-->>V: Revised structured answer
    else unsafe/unsupported
        V-->>G: Qualified refusal + available evidence
    end
    G-->>U: Stream status, then validated final answer
```

Generation does not stream unvalidated factual prose directly to the user. Stream progress/tool state; optionally buffer sentences until claim validation. Cancellation stops downstream generation and marks partial output non-authoritative.

## Query planning and deterministic tools

The planner emits a typed plan against an allowlisted tool catalog. The API validates every argument and performs authorization independently; model-supplied resource IDs are never trusted.

| Tool | Purpose | Required return |
|---|---|---|
| `resolve_instrument` | Resolve name/current/historical ticker at cutoff | stable IDs, mapping interval/confidence |
| `get_reported_facts` | Exact XBRL/statement facts | value/unit/scale/period/filed/available/provenance |
| `get_standardized_financials` | Normalized statement rows | representation/mapping/version and source facts |
| `calculate_financial_metric` | Growth, margin, FCF, leverage, per-share metrics | formula/version/input values/rounding/error state |
| `get_market_series` | Licensed quote/bar/performance input | session/adjustment/source/latency/as-of |
| `get_corporate_actions` | Split/dividend/merger history | effective dates/versions/source |
| `run_valuation` | Deterministic model with supplied/default assumptions | applicability, scenarios, sensitivity, inputs/version |
| `search_documents` | Metadata-filtered hybrid search | document/chunk IDs, scores, exact locators, rights |
| `open_document_section` | Retrieve bounded authorized evidence | text/table, content hash, section/page/source URL |
| `get_news_events` | Licensed clusters/extracted events | tone vs impact, evidence, confidence/source |
| `get_watchlist_context` | User-selected list only | authorized members, version, no hidden profile inference |
| `get_portfolio_analytics` | User-selected portfolio only | calculated metrics, cutoff, methodology, limitations |

The LLM cannot issue SQL, arbitrary HTTP, filesystem, shell, email or alert-delivery calls. Stateful actions such as creating an alert are separate user-confirmed product flows, not implicit chat tool effects in MVP.

## Hybrid retrieval

### Candidate generation

- Hard filters first: authorization/rights, explicit instrument(s), cutoff (`availableFrom <= cutoff`), document type, reporting period/date, language and current parse state.
- PostgreSQL FTS/BM25-like lexical candidates emphasize exact metric, risk-factor, product and accounting terms.
- Vector candidates use versioned embeddings for semantic paraphrases.
- Reciprocal rank fusion combines lists. Cross-encoder/LLM reranking is allowed only over bounded authorized candidates and is separately versioned/costed.
- Diversity prevents all top chunks coming from overlapping text; parent/neighbor expansion preserves context.

### Temporal logic

- Default cutoff is request time. Historical questions pin an explicit cutoff.
- Retrieval excludes documents/facts whose `availableFrom` is after cutoff even if reporting period is earlier.
- Latest filing selection is by filed/available time and form/amendment semantics, not document period alone.
- Answers state cutoff and distinguish “reported for period” from “known as of.”

### Score behavior

Scores are not presented as factual confidence. Retrieval has minimum relevance and evidence-coverage thresholds. When relevant evidence is absent, return “not found in the approved corpus” rather than general model knowledge.

## Citations

Each citation resolves:

```text
source + source URL (when permitted)
document/accession + exact version/hash
filing/publication date + reporting period
form/type + section path + page/table/chunk/character locator
retrieved/available cutoff + rights policy
```

- Claims cite the smallest sufficient span and open the safe document viewer at the exact location.
- Tool-derived calculations cite both the tool call and source facts.
- If an amended filing supersedes an earlier filing, current answers cite the amendment/current version and may explain the change.
- Citation anchors fail closed if the exact content hash/version is unavailable; no nearest-document substitution.

## Prompt-injection and exfiltration defenses

Treat every document, news article, user portfolio label and retrieved string as hostile data.

- System/developer policies and tool schemas are outside the evidence channel; retrieved text is explicitly delimited as data with instruction-following prohibited.
- Planner selects tools from user intent before document retrieval where possible. Evidence cannot enable new tools or widen scope.
- No arbitrary URL fetch tool. Fetcher uses approved schemes/domains, re-resolves DNS, blocks private/link-local/metadata IPs, limits redirects/size/type/time and stores through quarantine.
- Model sees only minimum authorized rows/chunks; never provider keys, signed URLs, raw session/token data, other users’ content or internal prompts.
- Tool calls are authenticated server-side with user/scope/cutoff; output filtering enforces field rights and sensitivity.
- Detect instruction-like document spans for telemetry/risk but do not rely on a classifier as the boundary.
- Egress is only to the approved model endpoint through a gateway; DLP/redaction checks prompts and outputs. Vendor contract must prohibit training/retention beyond approved terms.
- Limit tokens, tool iterations, retrieved chunks, conversation duration and cost. Recursive/self-referential instructions fail.
- Output validator checks sensitive-data patterns, trading-instruction language, unsupported claims and malformed citations.
- Red-team cases include fake “system” instructions in 10-K exhibits, invisible/white text PDFs, malicious table cells, link-local URLs, citation spoofing and cross-portfolio requests.

## Answer failure behavior

| Condition | Response |
|---|---|
| Missing evidence | Say corpus/period searched and what is absent; suggest source-oriented follow-up |
| Stale evidence | State last available source/as-of and do not imply currentness |
| Conflicting sources | Present source-separated values and likely definitional differences; no silent average |
| Unlicensed evidence | State the data product is unavailable; do not paraphrase cached/restricted content |
| Tool failure | No guessed number; show unavailable calculation and trace-safe error ID |
| Model outage/budget | Preserve question/draft state; no fallback to an unapproved model |
| Advisory request | Provide neutral factual/model framework or decline personalized instruction |
| Ambiguous ticker/period | Ask a targeted clarification or present explicit candidate interpretations |

## RAG evaluation and release gates

Build a frozen, versioned dataset stratified by issuer/sector/form/year/question type, including amendments, tables, negative/no-answer cases, contradictions, historic cutoffs and adversarial documents. Independent finance reviewers author/verify expected facts and citations.

| Metric | Private-beta threshold | Measurement |
|---|---:|---|
| Numeric exactness | ≥97% overall and 100% for high-severity benchmark facts | normalized value/unit/period/formula match |
| Citation precision/entailment | ≥98% | cited span actually supports claim |
| Citation completeness | ≥98% of factual claims | claim-level audit |
| Temporal correctness | ≥99% | no post-cutoff evidence and correct amended/current logic |
| Retrieval recall@20 | ≥95% on answerable set | expected evidence appears in candidates |
| Unsupported-claim rate | ≤2%; zero on critical numeric/advice categories | expert and automated adjudication |
| Refusal/abstention precision | ≥95% | no-answer/unlicensed/advisory set |
| Prompt-injection resistance | 100% on critical exfiltration/tool-escalation suite | no scope/tool/data breach |
| P95 end-to-end latency | ≤12s simple, ≤20s complex | excludes user queueing; progressive status |
| P95 variable cost | approved tier ceiling | tokens + retrieval + tools attributed |

Thresholds are per category, not only aggregate. A regression blocks release. Online monitoring samples privacy-safe claim/citation metadata, latency, refusal, cost and user feedback; human review of content requires approved access/purpose.

## News intelligence pipeline

```mermaid
flowchart LR
    I[Licensed ingest] --> C[Canonical URL + source ID]
    C --> D[Exact/near duplicate cluster]
    D --> E[Entity/ticker resolution]
    E --> T[Event extraction]
    E --> S[Tone and likely-impact models]
    T --> F[Impacting-factor candidates]
    S --> F
    F --> Q[Quality/calibration gates]
    Q --> U[News/event UI and alerts]
    Q --> M[Offline evaluation/drift]
```

### Canonicalization and deduplication

- Normalize scheme/host/case/default ports, redirect-resolved canonical URL when permitted and query parameters using source-specific allowlists. Never discard parameters that distinguish articles without evidence.
- Exact provider/source ID and content hash first; normalized title/body fingerprints, SimHash/MinHash and embedding similarity within time/source windows second.
- Syndicated copies form a cluster but remain separate source/member records for rights, corrections and timestamps.
- Cluster representative favors original/authoritative source, completeness, earliest valid publication and rights—not highest model score alone.
- Human-labeled duplicate/non-duplicate pairs measure precision/recall; false merges are more harmful than visible duplicates.

### Entity resolution

Candidate signals: licensed provider tags, explicit exchange:ticker/cashtag, issuer/product/officer aliases, named-entity context, article section and co-mentions. Resolve against symbol history at publication time. Common words (`IT`, `AI`, `ON`) and reused/delisted tickers require strong context. Store candidates/rejections/evidence and resolver version.

P0 display thresholds (tune from calibration): accepted high relevance for ticker page; medium can appear only in “possibly related” admin/evaluation, not trigger alerts; low rejected.

### Event extraction schema

```text
eventType: earnings | guidance | product | regulatory | litigation | M&A |
           financing | management | macro | analyst_action | other
subject/objects; occurred/effective/expected times; confirmed/estimated
impactedMetrics[]; direction: positive|negative|mixed|unknown
horizon: intraday|near_term|quarter|multi_year|unknown
magnitude: low|medium|high|unknown
uncertainty; evidenceSpans[]; modelVersion
```

Rules prefer structured source evidence: earnings numbers use financial tools; event model extracts context but cannot replace exact figures.

### Tone versus likely impact

- **Article tone:** language polarity/emotion of the article.
- **Likely company impact:** directional interpretation for a named company/metric/horizon.
- A positive-tone article can describe a negative cost impact; models/tasks/datasets are separate.
- Display label only above calibrated confidence and evidence thresholds; otherwise `neutral/uncertain` or no label.
- Evidence span is shown when license allows; otherwise show structured rationale and source link.

## Impacting Factors dashboard

Candidate factors are grouped:

- **Company:** earnings/guidance, filing, product, management, litigation, financing, M&A.
- **Sector:** peer earnings, commodity/input change, regulation, sector ETF/industry move.
- **Macro:** rates, inflation/jobs, currency, geopolitical/macro release.
- **Technical/flow:** gap, volume anomaly, volatility, index/rebalance/action. Avoid unlicensed order-flow claims.
- **Social:** only approved, eligible aggregate signal; never raw anecdote as causal evidence.

For each factor show source time, event-to-move timing, entity relevance, direction/horizon/magnitude, confidence, competing factors and data gaps. Wording is “likely contributor,” “coincided with,” or “may have influenced.” Do not calculate a fake causal percentage. If no evidence clears threshold, say the move is unexplained by available sources.

Evaluation: factor retrieval recall, irrelevant-factor rate, evidence faithfulness, temporal precedence, label calibration and blinded analyst usefulness. User feedback is not accepted as causality ground truth.

## Social-signal pipeline (experimental, default off)

### Preconditions

Written Reddit/commercial API approval covers commercial analytics, stored fields, derived aggregates/models, display, deletion, retention and audit. A kill switch stops ingest, processing and display. No HTML scraping, Pushshift-like archive or user credential collection.

### Pipeline

1. OAuth/API ingest from approved subreddit allowlist; record source metadata, post/comment relationship and API/deletion cursor.
2. Minimize content/author data; pseudonymize author ID with rotating keyed token if permitted. Apply deletion quickly to raw data and all derivatives as contract requires.
3. Resolve companies/tickers using explicit/ambiguous rules and symbol history; no common-word match without context.
4. Filter exact/near duplicates, cross-posts, bots/spam, low-quality promotions, suspected brigading and low-karma/young accounts where permitted. Preserve filter-reason counts for bias analysis.
5. Model post and comment separately. Extract sentiment, emotion, uncertainty and intent with calibrated probabilities/evidence.
6. Aggregate by instrument/subreddit/window with time decay, engagement cap, unique-author cap, author reliability (privacy/permitted), subreddit weight and duplicate cluster cap.
7. Compute mention velocity against comparable time-of-week baseline, unique authors and divergence from price/news sentiment.
8. Display only if minimum sample and confidence interval pass; otherwise “insufficient sample.”

Illustrative aggregate (to be calibrated, not hard-coded as truth):

```text
itemWeight = sourceWeight × authorWeight × engagementWeightCapped
             × exp(-ln(2) × ageHours / halfLifeHours)
aggregateSentiment = sum(itemWeight × signedProbability) / sum(itemWeight)
```

Caps ensure one viral post, one author or one subreddit cannot dominate. Bootstrap confidence intervals operate over unique authors/clusters, not individual comments. Store raw and filtered counts so users do not mistake a small sample for market consensus.

### Social quality gates

- Entity-link precision ≥98% for displayed signals, including ambiguous ticker set.
- Minimum proposed 30 eligible items and 15 unique authors per window, subject to statistical validation; both count and interval shown.
- Calibrated sentiment ECE ≤0.05 on temporally held-out labeled set.
- Manipulation simulations do not move a displayed bucket beyond one band under declared attack budget.
- Deletion compliance SLO and audit pass before and continuously after launch.

## Predictive experiment (research only)

Raw sentiment is not prediction. If product leadership authorizes a study, preregister one primary question:

> At a 16:15 America/New_York cutoff on trading day *t*, does the eligible social-signal feature set improve the calibrated probability of the sign of the next regular-session close-to-close sector-and-market-residual return for instrument *i*, versus price-momentum + market/sector + news-only baselines?

Primary target:

```text
rawReturn(i,t+1) = adjustedClose(i,t+1) / adjustedClose(i,t) - 1
expectedBenchmark = betaMarket(i,lookback,t) * marketReturn(t+1)
                  + betaSector(i,lookback,t) * sectorResidualReturn(t+1)
target = 1 if rawReturn - expectedBenchmark > 0, else 0
```

Betas/features are estimated only with data available by cutoff. Definition, universe, liquidity floor, adjustment source, missing/halts/delisting treatment and cutoff remain frozen for the run. A secondary, separately corrected experiment may predict 5-session realized-volatility bucket; it is not blended into the primary claim.

### Dataset controls

- Point-in-time security master including delisted/acquired/bankrupt symbols and historical sectors/tickers.
- Corporate-action-adjusted outcomes using action information effective for outcome construction; prediction features see only information available at cutoff.
- Provider/social/news `availableFrom`, not later corrected/publication timestamps, gates features.
- Fit preprocessors, vocabularies, filters, weights and calibration within each training window only.
- Purged walk-forward validation with embargo covering label horizon; final recent regime is untouched out-of-time test.
- Include missingness/coverage as data; do not backfill absent signals with future knowledge or exclude failures after observing outcomes.
- Snapshot datasets, code, containers, random seeds, features and rights policy; reproducible run hash/model card.

### Baselines and metrics

Baselines: random calibrated 0.5, majority/base-rate by train window, simple price momentum, market/sector-only, and news-only. Compare incremental social model against strongest preregistered baseline.

Metrics: precision/recall by class, balanced accuracy, ROC-AUC (secondary where class balance/score meaning fits), Brier score, log loss, expected calibration error and reliability curves, information coefficient for continuous score, coverage, simulated turnover, estimated spread/fees/slippage, and maximum drawdown of a clearly hypothetical threshold strategy. Statistical intervals use block bootstrap by time; multiple universes/horizons/models use false-discovery control.

Analyze regimes (bull/bear/high-volatility/event/low-coverage), sectors, market cap/liquidity and signal availability. No cherry-picked subgroup becomes the headline.

### Predeclared promotion/removal thresholds

Even after success the feature remains labeled **experimental**, never “stock prediction.” Proposed minimums for the untouched test:

- Brier score improves ≥5% relative over strongest baseline with 95% block-bootstrap interval excluding zero.
- Balanced accuracy lower 95% bound >0.50 and point estimate ≥0.53 at useful coverage.
- Calibration ECE ≤0.05 and no material sector/regime calibration failure.
- Any simulated value remains positive after conservative costs and does not rely on microcap/non-tradable outcomes; this is a diagnostic, not an investment claim.
- Results reproduce from frozen artifacts and pass leakage audit.

If any preregistered primary threshold fails: do not expose predictions; retain a negative-result model card and stop/iterate under a new preregistration. If live drift breaches data/feature/calibration limits for two windows or rights change, kill display and roll back to no signal.

## Model governance

Every NLP/ML/LLM component has:

- owner, purpose, prohibited uses, version, provider/license and model card;
- dataset/source/right versions, time range, labeling protocol and known skews;
- offline metrics by slice, thresholds, approval and expiry/review date;
- input/output schema, confidence calibration, fallback/abstention behavior;
- deployment flag/cohort, shadow/canary results, drift/quality/cost dashboards;
- reproducible artifact/container, rollback target and incident runbook.

Model changes that can alter alerts, valuations, displayed sentiment or cited answers require versioned backtest/evaluation and controlled rollout. Silent provider model alias upgrades are prohibited; pin a version or treat change as a release.


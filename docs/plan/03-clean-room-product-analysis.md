# Clean-Room Product Analysis

## Method and limits

Public pages were inspected on 2026-09-27 without authentication, paywall bypass, automated account creation, or restricted API access. Observations describe public information architecture and marketing claims, not proprietary implementation. They are inputs to original requirements; they are not specifications to clone.

No source text, brand, visual asset, private behavior, scoring formula, or page layout is to be copied. Screenshot/pixel matching and reuse of competitor-specific labels beyond generic financial terminology are prohibited. Provider facts remain governed by provider contracts.

## Public observations

### Multibagg AI

**Verified-public observations:**

- Public navigation groups an investor suite (dashboard, portfolio, timeline, discovery, watchlists), market explorer (screener, IPO, ETF, deals, movers), market pulse, deeper company/sector research, an AI assistant and alerts. The homepage explicitly frames the workflow as “Discover / Understand / Monitor.” [Homepage](https://www.multibagg.ai/)
- The investor-suite page publicly describes an all-in-one dashboard for portfolio tracking, watchlist management, timeline and AI analytics. [Investor's Suite](https://www.multibagg.ai/investors-suite)
- Market Explorer exposes screeners, IPOs, ETFs, movers and deal discovery for Indian markets. [Market Explorer](https://www.multibagg.ai/market-explorer)
- Public pricing separates usage by AI prompt allowance, portfolio connections/sync frequency, watchlist capacity, saved screens, filing/document history, discovery depth, charts and markets. Some professional features are marked upcoming. [Pricing](https://www.multibagg.ai/pricing)

**Original deductions:**

- Organize around research intent rather than provider data types; keep discover/understand/monitor as a product loop, not a copied visual treatment.
- Entitlements must be declarative and server-enforced because cost drivers differ: AI calls, active monitored symbols, history depth, refresh rate and premium data.
- Alerts and portfolio context create retention only when their evidence is inspectable; the platform should make alert evaluation and source state first-class.

**Do not copy:** “Iris,” plan names, text, WhatsApp-oriented presentation, Indian-market taxonomy, imagery, colors, layout, proprietary screens or undocumented behavior.

### StockAnalysis.com

**Verified-public observations:**

- Public navigation puts stock search, screener, exchanges, comparisons, earnings, industries, lists, corporate actions, IPOs, ETFs, analyst data, news, technical/fundamental charts, movers and heatmap close together. [Homepage](https://stockanalysis.com/)
- A public stock page uses an information-dense tab model: overview, financials, forecast, statistics, metrics, dividends, history, profile and chart. It places quote/session state, key metrics, profile, financial performance, analyst summary and news in one scan. [Example AAPL page](https://stockanalysis.com/stocks/aapl/)
- Public forecast pages visibly distinguish source providers and update cadence for consensus and individual analyst data. [Example forecast page](https://stockanalysis.com/stocks/aapl/forecast/)

**Original deductions:**

- A ticker route should be stable, fast and tab-deep-linkable. A summary rail can preserve quote, watchlist and alert actions across tabs.
- Dense tables are a feature when hierarchy, sticky identifiers, units, periods and source state are clear.
- Licensed estimates must be visibly source-separated from reported financials and platform calculations.

**Do not copy:** table layouts, prose, metric ordering, page styling, data, branding, chart appearance or plan gates.

### Perplexity Finance

**Verified-public observations:**

- The public Finance URL is heavily client-rendered and did not expose a complete anonymous feature inventory in the inspected response; detailed behaviors are therefore not asserted.
- A first-party changelog states that Finance added a natural-language stock screener, independent research reports, and company earnings documents such as slides, reports and releases. [Perplexity changelog, 2025-07-24](https://www.perplexity.ai/changelog/what-we-shipped-july-25th)

**Original deductions:**

- Natural-language interaction is valuable as a translation layer to explicit, reviewable filters—not as an opaque screener result.
- Q&A should open exact source sections and expose tool execution; conversational convenience must not obscure deterministic data operations.

**Hypotheses requiring validation:** current anonymous/paid Finance routes, live quote entitlements, portfolio behavior, citation granularity and feature limits.

**Do not copy:** interaction wording, answer layouts, iconography, generated summaries or branded research modes.

### INDmoney U.S. stocks

**Verified-public observations:**

- The public page presents search/discovery by popularity, themes, market cap and industry; it advertises watchlists/price alerts, fractional investing and trading features. [INDmoney U.S. stocks](https://www.indmoney.com/us-stocks)
- The same public page describes USD/INR funding/cost/tax concepts for Indian users. Tax statements on a marketing page are not accepted as platform tax rules; qualified review and authoritative sources are required.
- Official Indian Income Tax guidance says resident users may have Schedule FA/FSI/TR foreign-asset/income reporting obligations; this reinforces an informational-only portfolio boundary. [Income Tax Department guide](https://www.incometax.gov.in/iec/foportal/sites/default/files/2026-02/Step%20by%20Step%20Guide%20FA%20FSI.pdf)

**Original deductions:**

- India-based users need native USD amounts plus dated INR conversion, explicit FX contribution, calendar/tax-year clarity, and data export—not embedded tax conclusions.
- A portfolio connection must prove the exact U.S.-account product and consent model; brand adjacency between INDmoney and INDstocks is not proof of API coverage.

**Do not copy:** trading funnel, financial claims, fee/tax copy, screen designs, theme taxonomies or broker workflows.

## Cross-product opportunity map

| User need | Common public pattern | Original product response |
|---|---|---|
| Start quickly | Global ticker search and market summary | Command/search entry with stable instrument resolution and clear market session |
| Scan a company | Dense overview plus tabs | Persistent evidence rail + task-oriented tabs + saved compact/detailed density |
| Reduce tab switching | Data, documents, news and assistant together | Shared entity/time context with source-class separation |
| Personal relevance | Watchlist/portfolio/timeline | Explicit context selector; no hidden personalization or suitability inference |
| Understand changes | Movers, timelines, alerts | “Likely contributors” evidence board with competing explanations and uncertainty |
| Manage cost | Tiered limits | Entitlement dimensions tied to vendor/compute cost, visible usage meter and graceful limit states |
| Trust AI | Source-based answers | Exact section citations, numeric tools, point-in-time cutoff, abstention and evaluation gate |

## Original visual direction

- Neutral, calm, data-first palette with semantic gain/loss colors that are never the sole encoding.
- Typography optimized for long-form reading and tabular numerals; compact/comfortable density toggle.
- Stable left navigation on desktop, ticker context header, local tab navigation, optional right evidence drawer.
- Provenance “data strip” under section headings: source, as-of, delay, status, methodology link.
- Avoid glowing gradients, chat bubbles as the primary UI, decorative AI imagery, anthropomorphic assistant branding and animation without information value.
- Mobile view prioritizes current state, key metrics, events and alert actions; deep tables use chosen columns, horizontal containment and downloadable accessible alternatives.

## Clean-room delivery rules

1. Designers work from this requirement set and original tokens/components, not competitor screenshots.
2. Engineers receive platform-owned domain/API contracts, not scraped competitor payloads.
3. Product names, microcopy, illustrations and explanatory prose are independently authored and counsel-reviewed where claims are involved.
4. Competitive research artifacts record URL/date/status; authenticated behavior is not investigated without permission.
5. A pre-launch review checks confusing similarity, licensed attribution and unsupported comparative claims.


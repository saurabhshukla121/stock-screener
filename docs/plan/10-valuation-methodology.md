# Deterministic Valuation Methodology

## Principles and non-advice boundary

- An LLM never invents, interpolates or “reasons to” a price. Versioned deterministic functions calculate outputs from explicit inputs.
- Valuation is a range conditioned on assumptions and model applicability, not intrinsic truth or a personalized recommendation.
- Every run is immutable and reproducible from model version, source fact versions, market/FX input, cutoff and assumption set.
- Results show bear/base/bull scenarios, sensitivity, terminal-value dependence, model disagreement, stale/conflicted inputs and limitations.
- If inputs/business type make a model inappropriate, the service abstains with reasons.

## Common input contract

| Input group | Required fields |
|---|---|
| Identity/cutoff | stable instrument/listing, valuation cutoff, fiscal/calendar mapping, reporting currency, price currency |
| Capitalization | diluted/basic shares and period, options/convertibles treatment, debt/leases, cash/non-operating assets, minority interest, investments, pension/other claims |
| Operations | historical standardized and as-reported revenue, margins, tax, D&A, capex, working capital, FCF; period/source/restatement |
| Market assumptions | risk-free rate, equity risk premium, beta method/window, credit spread/cost of debt, marginal tax, sector/macro where used |
| Forecast assumptions | horizon, growth, margins, reinvestment, tax, WACC path, terminal method/growth/multiple |
| Provenance | classification, source record/period/as-of, available time, transformation/version, quality/conflict |

Rules:

- Normalize units/currency before arithmetic. Use period-average FX for flows and period-end FX for balance items only when a multi-currency model explicitly requires it.
- Adjust per-share outputs for split/share basis at the valuation cutoff.
- Separate reported GAAP/IFRS facts, provider estimates, platform forecasts and user overrides.
- Missing inputs are not zero. Every default has rationale, allowed range, owner and version.

## Applicability service

Before calculation, return `APPLICABLE`, `APPLICABLE_WITH_LIMITATIONS` or `NOT_APPLICABLE` for each model.

| Model | Positive signals | Reject/qualify conditions |
|---|---|---|
| FCFF DCF | Operating business, interpretable revenue/margins/reinvestment, plausible path to stable FCF | Financial institution, structurally negative/undefined FCF without credible normalization, unresolved restatement, terminal assumptions dominate excessively |
| FCFE DCF | Equity cash flows meaningful and leverage policy modelable | Debt changes are primary operating input or leverage unstable |
| Reverse DCF | Current enterprise/equity price and coherent cash-flow base | Same applicability issues as forward model; negative base can require alternative solved variable |
| Comparable multiples | Sufficient economically similar peers and positive/meaningful denominator | Fewer than minimum peers, negative/near-zero denominator, accounting definitions incomparable |
| Historical bands | Stable business/accounting/metric and enough point-in-time history | Regime/business model/capital structure changed, denominator sign crosses, survivorship/backfilled history |
| Dividend discount | Established sustainable dividends and payout tied to distributable earnings | Irregular/no dividend, buybacks dominate, payout unsustainable |
| Residual income / P-B | Bank/insurer with meaningful book equity and ROE/cost of equity | Book capital unreliable, regulatory/capital data insufficient |
| REIT NAV/AFFO | Property asset detail or defensible cap rates; FFO/AFFO mappings | Insufficient property/debt/lease data or inconsistent AFFO adjustments |
| Venture/revenue scenarios | Pre-profit but unit economics/revenue path can be scenario-modeled | Labeled high uncertainty; never presented as ordinary DCF confidence |

Hard blocks: stale beyond policy without acknowledgement, unresolved currency/share basis, missing net-debt components, unsupported terminal parameters, or data-quality incident on critical inputs.

## Multi-stage FCFF DCF

### Core equations

For forecast year `t`:

```text
EBIT_t = Revenue_t × OperatingMargin_t
NOPAT_t = EBIT_t × (1 - EffectiveTaxRate_t)
FCFF_t = NOPAT_t + D&A_t - Capex_t - ΔNWC_t

PV_FCFF = Σ[t=1..N] FCFF_t / Π[k=1..t](1 + WACC_k)
```

When reinvestment is modeled from economics rather than line items:

```text
Reinvestment_t = ExpectedGrowth_t / ReturnOnInvestedCapital_t × NOPAT_t
FCFF_t = NOPAT_t - Reinvestment_t
```

Do not mix both approaches without reconciling them. Negative working capital and capitalized R&D/leases use explicit industry/accounting policies.

WACC:

```text
CostOfEquity = RiskFree + Beta × EquityRiskPremium + approved premia
AfterTaxCostOfDebt = PreTaxCostOfDebt × (1 - MarginalTaxRate)
WACC = E/(D+E) × CostOfEquity + D/(D+E) × AfterTaxCostOfDebt
```

Weights use market-consistent debt/equity definitions; leases and preferred/minority claims are declared. A beta default is never hidden. The UI exposes risk-free date/source, ERP version, beta source/window/frequency and debt spread method.

### Terminal value

Gordon growth:

```text
TerminalValue_N = FCFF_(N+1) / (WACC_terminal - g_terminal)
FCFF_(N+1) = FCFF_N × (1 + g_terminal)
```

Invariant: `WACC_terminal > g_terminal` by a configured safety margin. Terminal growth must be defensible relative to long-run nominal economic growth/currency; no automatic use of recent company growth.

Exit multiple may be a secondary cross-check:

```text
TerminalValue_N = TerminalMetric_N × SelectedMultiple
```

The selected multiple links to comparable/historical evidence and creates circularity warnings. Do not average Gordon and exit results silently.

Bridge to equity and per share:

```text
EnterpriseValue = PV_FCFF + PV_TerminalValue
EquityValue = EnterpriseValue
            - DebtAndLeaseClaims
            - PreferredAndMinorityClaims
            - OtherDebtLikeItems
            + CashAndNonOperatingAssets
PerShareValue = EquityValue / DilutedSharesAtCutoff
```

Show every bridge line and source. If options/convertibles require treasury-stock or if-converted treatment, version that policy.

### Forecast construction

- Default explicit horizon: 5 years, extend to 10 only when transition to stable state needs it.
- Revenue growth, operating margin, tax and reinvestment fade toward explicit stable-state assumptions using a declared linear/geometric/custom schedule.
- Provider estimates, if licensed, can seed near-term years but stay labeled `PROVIDER_SUPPLIED`; later years are `ESTIMATED` platform/user assumptions.
- Normalize one-time items through a separately reviewable mapping. Never let an LLM decide numeric normalization in production.

## Reverse DCF

Reverse DCF solves for one named assumption that makes modeled equity value equal current price, holding all others fixed.

Examples:

```text
Find revenue CAGR x such that:
DCF(RevenueGrowth=x, margins, reinvestment, WACC, terminal) / shares = currentPrice

Find steady operating margin m or implied stable ROIC under fixed growth.
```

Use a bounded root solver (bisection/Brent) with declared bounds/tolerance/max iterations. Return:

- solved variable and feasible range;
- all held-constant assumptions;
- whether the root is unique in the tested interval;
- residual error and convergence status;
- historical/peer context without calling the market “wrong.”

No solution or multiple roots yields a qualified result, not an extrapolated number.

## Comparable-company multiples

### Peer selection

Deterministic scored selection uses:

- same industry/business-model tags and revenue segment similarity;
- geography/currency/accounting compatibility;
- scale (revenue/assets/market cap), growth, margin, leverage and profitability stage;
- data completeness and as-of alignment;
- exclusions for distressed, structurally different, recent shell/reorganization or stale companies.

Store peer candidate score/reasons/version. Minimum proposed set: 5 valid peers, target 8–15. User edits create a custom set; output names the change.

### Metrics

Prefer denominator appropriate to capital structure and sector:

- EV/Revenue for pre-profit/high-growth with gross-margin/revenue-quality caveat.
- EV/EBITDA or EV/EBIT where operating profit is meaningful and lease/accounting treatment aligned.
- P/E only with positive normalized comparable earnings.
- P/B and P/TBV with ROE for banks/insurers.
- P/FFO, P/AFFO and NAV/cap rates for REITs.

Use median as base with robust percentile range (for example 25th–75th) after documented winsorization/outlier policy; bear/bull are not automatically minimum/maximum. Apply target metric consistently:

```text
ImpliedEV = TargetMetric × SelectedEVMultiple
ImpliedEquity = ImpliedEV - NetDebtAndClaims + NonOperatingAssets
ImpliedPerShare = ImpliedEquity / DilutedShares
```

Display raw peer table, metric dates, numerator/denominator definitions, adjustments and excluded peers.

## Historical multiple bands

- Build point-in-time daily/weekly multiple series from price/EV and the financial information then known, not today’s restated TTM backfilled into history.
- Split/action-adjust price/share basis consistently and avoid denominator look-ahead.
- Require proposed ≥5 years and ≥750 valid trading observations spanning conditions; otherwise qualify.
- Show median and percentile bands, current multiple, denominator trend and structural-break warnings.
- Map bands to implied value only if denominator is positive, comparable and forecast horizon is explicit.

Historical cheapness is not fair value. If the business/regime changed, show the series but reject it as a valuation anchor.

## Dividend discount model

Gordon model for stable dividend payers:

```text
EquityValuePerShare = Dividend_(1) / (CostOfEquity - g)
```

Multi-stage:

```text
Value = Σ Dividend_t/(1+Ke)^t + TerminalDividend_(N+1)/(Ke-g)/(1+Ke)^N
```

Applicability checks: positive established distributions, sustainable payout/free-cash generation, stable leverage/capital needs, `Ke > g`. Include buyback context; do not treat dividends as the sole equity return policy where repurchases dominate.

## Sector-specific alternatives

### Banks

Primary: excess-return/residual-income and justified P/B/P/TBV.

```text
ResidualIncome_t = (ROE_t - CostOfEquity_t) × BeginningBookEquity_t
EquityValue = CurrentBookEquity + PV(ResidualIncome_t) + PV(TerminalResidualIncome)
```

Inputs: tangible/common equity, ROE, credit costs, NIM, capital ratios and payout. Do not subtract deposits as ordinary debt or use generic FCFF.

### Insurers

Residual income/P-B with book value, ROE, cost of equity, solvency/capital, underwriting profitability and reserve-quality caveats. Embedded value only when reliable/available and definition disclosed.

### REITs

- NAV: property NOI/cap rate or asset value, plus other assets, less debt/preferred/claims, divided by diluted shares/units.
- P/FFO or P/AFFO with explicit reconciliation from GAAP net income and provider/company adjustment definition.
- DDM as cross-check for stable distributions.

Property-level cap rates and AFFO adjustments are data-intensive; abstain if unavailable rather than invent.

### Pre-profit companies

- Revenue/gross-profit comparable scenarios, probability-weighted operating outcomes, or long-horizon DCF only with explicit path to positive unit economics.
- Scenario probabilities are user/platform estimates with no false precision; output confidence is low and range wide.
- No terminal-growth DCF if modeled FCF never reaches a coherent stable state.

## Analyst consensus aggregation

Only when licensed. Keep separate from deterministic intrinsic models.

- Store individual or aggregate target source, announced/as-of, target horizon, currency, rating action and contributor count per rights.
- Exclude stale targets by declared policy (for example >180 days or predating material restatement/transaction) but show policy/counts.
- Report low/median/mean/high and distribution/contributor count; base uses median. Do not weight by proprietary analyst ranking unless rights/method are disclosed.
- Never call consensus “fair value” or blend it into DCF without an explicit, visible ensemble method.

## Scenarios and sensitivity

### Scenario contract

| Dimension | Bear | Base | Bull |
|---|---|---|---|
| Revenue/growth | Lower defensible path | Central explicit path | Higher defensible path |
| Margin/ROE | Downside normalization | Expected normalization | Upside with operational evidence |
| Reinvestment/credit/capex | Higher burden/lower returns | Central | Better efficiency, bounded |
| Discount rate | Higher risk | Central | Lower but evidence-bounded |
| Terminal | Lower growth/multiple | Central | Higher but stable-economy constrained |

Scenarios are coherent assumption bundles, not independent min/max toggles that create impossible combinations.

### Required sensitivity

- DCF: WACC × terminal growth (or exit multiple) matrix, normally 5×5 or 7×7.
- Banks/insurers: cost of equity × terminal ROE/growth.
- REIT NAV: cap rate × NOI/occupancy or debt/refinancing assumption.
- Pre-profit: revenue CAGR × terminal margin/multiple.

Highlight central cell and invalid cells (`WACC <= g`, negative/share anomalies). Persist full grid input and output to reproduce UI.

## Fair-value range and disagreement

For each applicable model produce an interval from coherent scenarios. Do not create a single weighted “truth” by default.

Model disagreement display:

- model ranges side by side;
- overlap ratio and normalized spread;
- reasons (different cash-flow vs market-relative assumptions, data insufficiency, sector applicability);
- input freshness and sensitivity/terminal-value concentration.

If an approved composite is later added, its weights are versioned, justified and visible. Wide disagreement lowers confidence; it is not smoothed away.

## Discount/premium

```text
DiscountOrPremiumPercent = (ScenarioValue / CurrentComparablePrice - 1) × 100
```

Price must share currency/share basis and specify session/source/latency/as-of. Label positive as “model value above market price” or “discount to scenario value” carefully; never as guaranteed upside.

## Exit-zone concepts

Replace “sell price” with user-controlled, transparent objects:

1. **Trim/exit price alert:** a user-entered price crossing; platform does not recommend the threshold.
2. **Valuation-based overvaluation zone:** selected model/scenario upper band with model/version/horizon and refresh policy.
3. **Thesis-break condition:** objective metric/event predicate chosen by user (e.g., leverage above X, guidance below Y) with source/cadence.
4. **Risk-control threshold:** portfolio/user-defined drawdown, concentration or volatility condition—not suitability advice.
5. **Scenario target:** value conditional on named assumptions and horizon.

UI copy: “Condition met” / “threshold crossed,” never “sell now.” Alerts include delayed-data implications and original user/model source.

## Confidence and limitations

Do not present an opaque 87% “confidence.” Use calibrated/structured components:

- data coverage and recency;
- source agreement/restatement status;
- model applicability grade;
- scenario range width relative to price;
- terminal value percentage;
- sensitivity to 100 bp WACC/selected key input;
- historical forecast error or estimate dispersion where licensed;
- peer-set count/similarity.

Map to `HIGH/MEDIUM/LOW` only through a versioned rubric and show component reasons. It describes model robustness, not probability the price will reach the range.

## Validation and error handling

- Validate all units, sign conventions, finite values, bounds and accounting bridges before solve.
- Use decimal arithmetic and declared rounding only at presentation boundaries.
- Root solving/grid calculations record convergence/residuals; overflow/invalid denominators yield typed failure.
- Recompute when a critical input version changes, but retain prior run and show change attribution.
- If current price/feed is stale, valuation may still be calculated at the requested cutoff; discount/premium is stale/omitted accordingly.
- User assumption overrides never mutate default/model governance; they create an owned assumption set.

## Golden models and property tests

Golden cases are independently constructed in reviewed spreadsheets/code for mature industrial, high-growth profitable, bank, insurer, REIT, dividend payer and pre-profit abstention. Include restatement, split, multi-currency and negative denominator cases.

Properties:

- Increasing forecast cash flow while all else fixed does not reduce DCF value.
- Increasing WACC while `WACC > g` does not increase DCF value.
- Increasing net debt while all else fixed does not increase equity value.
- Split-adjusting shares and price consistently preserves total equity value.
- PV components sum to enterprise/equity bridge within decimal tolerance.
- Lot/accounting inputs cannot leak into company valuation unless explicitly selected and authorized.
- Invalid applicability always prevents a public numeric range.

## Governance and release

- Finance/model-risk owner approves model formula/version, defaults/ranges, mappings and material changes.
- Shadow recompute compares new version on a representative universe; investigate distribution/sector outliers.
- Canary by internal cohort then small beta; existing saved scenarios pin old version until user migrates or policy explicitly marks unsupported.
- Rollback switches default model version; immutable runs remain viewable with retirement banner.
- Quarterly review plus event-driven review after rate regime shifts, accounting changes, major data-provider mapping changes or discovered defects.


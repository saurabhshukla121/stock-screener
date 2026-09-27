# U.S. Stock Intelligence Platform — Implementation Plan

**Plan date:** 2026-09-27  
**Plan status:** Pre-implementation / decision required  
**Repository state:** Empty greenfield workspace; see [repository audit](01-repository-audit.md).  
**Audience:** Product, engineering, data, security, legal/compliance, finance, and vendor-procurement teams.

This plan defines an executable path to a research and decision-support product for U.S. equities. It deliberately does **not** authorize brokerage, automated trading, personalized buy/sell advice, unlicensed data redistribution, Reddit scraping, or credential-based INDmoney automation.

## How to use this plan

1. Read the [executive plan](00-executive-plan.md), especially the go/no-go gates.
2. Resolve the blocking commercial/legal questions in [open questions](15-open-questions.md).
3. Record approved choices in the [ADR backlog](adr/README.md).
4. Execute the vertical slices in [delivery roadmap](13-delivery-roadmap.md), in dependency order.
5. Use the requirement IDs, data/API contracts, acceptance criteria, and test IDs as the delivery traceability chain.

## Documents

| File | Purpose |
|---|---|
| [00-executive-plan.md](00-executive-plan.md) | Scope challenge, MVP, architecture summary, critical path, cost envelope, go/no-go decisions |
| [01-repository-audit.md](01-repository-audit.md) | Evidence-backed current-state audit and proposed repository conventions |
| [02-product-requirements.md](02-product-requirements.md) | Personas, requirements, scope matrix, provenance contract, suitability boundaries |
| [03-clean-room-product-analysis.md](03-clean-room-product-analysis.md) | Public product observations, original derivations, and clean-room limits |
| [04-information-architecture.md](04-information-architecture.md) | Routes, hierarchy, responsive behavior, states, and user journeys |
| [05-system-architecture.md](05-system-architecture.md) | Contexts, components, runtime/deployment diagrams, failure design, caching |
| [06-data-providers-and-licensing.md](06-data-providers-and-licensing.md) | Provider matrix, verification status, licensing gates, INDmoney spike |
| [07-domain-model-and-data-schema.md](07-domain-model-and-data-schema.md) | Logical schema, keys, temporal/lineage model, ER diagram, retention |
| [08-api-and-event-contracts.md](08-api-and-event-contracts.md) | REST, SSE, event contracts, examples, idempotency and error semantics |
| [09-ai-rag-and-sentiment.md](09-ai-rag-and-sentiment.md) | RAG, structured tools, citations, prompt-injection controls, social experiment |
| [10-valuation-methodology.md](10-valuation-methodology.md) | Deterministic models, formulas, applicability, scenarios, exit-zone concepts |
| [11-security-compliance-threat-model.md](11-security-compliance-threat-model.md) | Threats, controls, privacy, entitlements, and required legal review |
| [12-testing-observability-slos.md](12-testing-observability-slos.md) | Test pyramid, fixtures, SLOs, telemetry, quality gates, recovery objectives |
| [13-delivery-roadmap.md](13-delivery-roadmap.md) | Dependency graph, vertical slices, epics, rollout, team topology, costs |
| [14-risk-register.md](14-risk-register.md) | Prioritized risks, owners, triggers, mitigations, contingencies |
| [15-open-questions.md](15-open-questions.md) | Blocking and non-blocking decisions by owner, including final go/no-go list |
| [adr/README.md](adr/README.md) | ADR template and initial decision backlog |

## Evidence labels

The documents use these labels consistently:

- **Observed:** directly inspected in this repository or on a cited public page on 2026-09-27.
- **Verified-public:** supported by a cited first-party/public document, but not a substitute for a contract.
- **Commercial-confirmation:** capability, display, derived-data, or price term must be confirmed in a signed vendor agreement.
- **Hypothesis:** product behavior inferred from public marketing/UI and requiring validation.
- **Recommendation:** proposed design, not an existing fact.
- **Decision required:** work must not proceed beyond the named gate without an accountable approval.

## Requirement traceability convention

IDs are stable across the plan:

- `FR-*`: functional product requirement.
- `PRV-*`: provenance/freshness requirement.
- `NFR-*`: nonfunctional requirement.
- `SEC-*`: security/privacy requirement.
- `VAL-*`: valuation requirement.
- `AI-*`: RAG/ML requirement.
- `EP-*`: delivery epic.
- `ADR-*`: architecture decision.

A P0 feature is not complete unless its requirement is linked to a bounded context, schema, endpoint/event, acceptance criterion, test, telemetry, security review, and rollback mechanism. The canonical matrix is in [13-delivery-roadmap.md](13-delivery-roadmap.md#p0-traceability-matrix).

## Global product rule

Every quote, financial fact, estimate, computed metric, valuation result, event inference, sentiment score, and AI answer must expose:

```text
source/provider · source record/document · observed/filing period
as-of time · ingested time · processing/model version
reported | provider-supplied | calculated | estimated | AI-generated
fresh/delayed/stale/partial/corrected · assumptions · confidence/limitations
```

This metadata is part of the domain and API contract, not optional UI decoration.


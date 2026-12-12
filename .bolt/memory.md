# Project memory

## Product intent & audience

- Java 17 / Spring Boot / Maven app that scans messages/website offers (student-oriented: fees, certificates, ₹ amounts) and classifies scams.
- Verdicts: SAFE / UNVERIFIED / LIKELY_SCAM, from a 4-tier weighted scorer: ML 25%, rules 35%, domain checks 20%, payment engine 20%.
- UI: result page renders four signal cards + rule evidence; new backend signals surface on scan page when added to saved scan and response. Also has Community Reports and research pages (untouched so far).

## Brand personality & voice

- Output copy is plain, safety-critical, and student-friendly; avoids alarming false positives (see negation fix rationale).

## Visual design & UX direction

- Server-rendered templates (Thymeleaf-style) showing per-signal status cards, e.g. threat-list status ("Not on threat list" / "Dangerous site — confirmed threat" / "Not checked") and rule evidence.
- New backend checks are surfaced by adding them to the saved scan object and response DTO so the existing card layout picks them up.

## Decisions, constraints & rationale

- Baseline before changes: 17 tests passing; after upgrade: 25 passing, app packages into a runnable jar.
- Fixed defects: (1) four dead rules (R17, R18, R20, R23) matched placeholder tokens never injected from domain checks — now fire from real verification results; (2) no negation handling — shared negation detector wired into rule engine and payment engine, including optional-context wording ("optional certificate fee"); regression tests added.
- Real integrations replaced guesses: Safe Browsing v4 `threatMatches:find` (v5 search rejected the key; v4 verified with a confirmed MALWARE match, 1-hour cache for quota), real DNS MX lookups, real RDAP domain-age via `DomainIntelligenceService`. Known corporate domains still count as valid MX when DNS probing fails.
- Safety-critical invariant: a confirmed Safe Browsing threat forces maximum-risk verdict that no other factor can reduce.
- API keys supplied by the user are wired in via application config; never store key values in memory or code artifacts.
- Environment quirks: Maven Central rate-limits (429); use the Google Cloud mirror for dependencies. Browser preview can't run here — logic is test-verified only, not click-tested.
- Caching on Safe Browsing and RDAP/DNS lookups to avoid repeat queries.

## Open questions & assumptions

- Gemini contextual analysis: key is configured but not wired into the scan pipeline; intended to run only on ambiguous payment requests — self-contained next step.
- Community Reports and research pages need review/upgrade eventually.
- UI should be manually verified in a browser-capable environment since tests cover logic only.
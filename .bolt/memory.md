# Project memory

## Product intent & audience

- Java 17 / Spring Boot / Maven app (StudentShield) that scans messages/website offers (student-oriented: fees, certificates, ₹ amounts) and classifies scams.
- Verdicts: SAFE / UNVERIFIED / LIKELY_SCAM, from a 4-tier weighted scorer: ML 25%, rules 35%, domain checks 20%, payment engine 20%.
- Pages: scanner (index), scan result, plus Community Reports and research pages (untouched).

## Brand personality & voice

- Plain, safety-critical, student-friendly copy; avoids alarming false positives (see negation fix rationale).
- Honesty about uncertainty: unavailable checks labelled "unknown, not proof either way"; risk score explicitly labelled as an "illustrative risk index", not a probability.

## Visual design & UX direction

- Shared stylesheet at `src/main/resources/static/css/studentshield.css`, linked into index.html and scan-result.html. Identity: deep navy background, teal accents, clean typography; dashboard feel with consistent panels, subtle borders, improved spacing.
- Responsive single-column mobile reflow, accessible focus states, reduced-motion support.
- Scan-result page is an evidence dashboard: verdict banner + risk index, four-signal breakdown, evidence rows (Safe Browsing, domain age, MX, impersonation, free-hosting, recruiter email, payment findings) each labelled **Verified / Warning / High risk / Not checked / Source unavailable**, triggered rules with quoted evidence, verdict-specific actions, limitations note.
- Pattern for surfacing new backend signals: add them to the saved scan object and response DTO so dashboard rows render.

## Decisions, constraints & rationale

- 25 tests passing (up from baseline 17); app packages into a runnable jar.
- Fixed defects: (1) four dead rules (R17, R18, R20, R23) matched placeholder tokens never injected from domain checks — now fire from real verification results; (2) no negation handling — shared negation detector wired into rule engine and payment engine, including optional-context wording; regression tests added.
- Real integrations: Safe Browsing v4 `threatMatches:find` (1-hour cache for quota), real DNS MX lookups, real RDAP domain-age via `DomainIntelligenceService`. Corporate domains still count as valid MX when DNS probing fails. Caching on Safe Browsing and RDAP/DNS to avoid repeat queries.
- Safety-critical invariant: a confirmed Safe Browsing threat forces maximum-risk verdict no other factor can reduce.
- Verification statuses (Safe Browsing, MX, domain age) persisted with each scan; a scan saved before a full app restart reopens with complete evidence; file-backed database included in container image.
- Frontend verified in live browser: both pages 200, stylesheet serves, saved scan renders.
- API keys supplied by the user are wired via application config; never store key values in memory or code artifacts.
- Environment quirks: Maven Central 429 rate limits — use Google Cloud mirror locally; Dockerfile does not yet use the mirror. Thymeleaf template JS string collisions require escaped characters.
- **Deployment resolution: Bolt hosting supports only JavaScript apps; Java/Docker deploys are not possible there.** The recurring npm ENOENT failure is the platform's Node build step failing on a project with no `package.json` — not a stray-file issue (earlier stray-lock theory disproved). Chosen path: deploy via the existing Dockerfile + Render service definition through a GitHub connection; alternatives were platform support or a JS rewrite (rejected — working Java app with tests).
- Dockerfile: multi-stage Maven build, non-root user, respects platform port variable, runs on 8080.

## Open questions & assumptions

- Gemini contextual analysis: key configured but not wired into the scan pipeline; intended for ambiguous payment requests only — self-contained next step.
- Community Reports and research pages need review/upgrade eventually.
- External deployment (GitHub → Render via Dockerfile) not yet confirmed working; user may need help with the connection/setup.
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
- Scan-result page is an evidence dashboard: verdict banner + risk index, four-signal breakdown, then evidence rows (Safe Browsing status, domain age, MX status, impersonation, free-hosting, recruiter email, payment findings) each labelled **Verified / Warning / High risk / Not checked / Source unavailable**, triggered rules with quoted evidence, verdict-specific recommended actions, and a limitations note.
- Pattern for surfacing new backend signals: add them to the saved scan object and response DTO so the dashboard rows render.

## Decisions, constraints & rationale

- Baseline 17 tests passing; after upgrade 25 passing; app packages into a runnable jar.
- Fixed defects: (1) four dead rules (R17, R18, R20, R23) matched placeholder tokens never injected from domain checks — now fire from real verification results; (2) no negation handling — shared negation detector wired into rule engine and payment engine, including optional-context wording; regression tests added.
- Real integrations: Safe Browsing v4 `threatMatches:find` (v4 over v5; 1-hour cache for quota), real DNS MX lookups, real RDAP domain-age via `DomainIntelligenceService`. Corporate domains still count as valid MX when DNS probing fails.
- Safety-critical invariant: a confirmed Safe Browsing threat forces maximum-risk verdict no other factor can reduce.
- New verification statuses (Safe Browsing, MX, domain age) are persisted with each scan so evidence remains visible on later result views.
- Persistence verified: a scan saved before a full app stop/restart reopens with complete evidence; file-backed database is included in the container image.
- Frontend confirmed working in a live browser session: both pages return 200, stylesheet serves, saved scan result renders correctly. No tests required for this verification.
- API keys supplied by the user are wired via application config; never store key values in memory or code artifacts.
- Environment quirks: Maven Central rate-limits (429) — use Google Cloud mirror for dependencies locally; the Dockerfile does not yet use the mirror, so 429-style build failures mid-deploy may need the mirror added to the Docker build. Thymeleaf template JS string collisions required escaped characters — watch for this when editing templates.
- Caching on Safe Browsing and RDAP/DNS lookups to avoid repeat queries.
- Deployment: platform auto-detects build type from repo root. An empty `package-lock.json` (no `package.json`) causes Node.js detection and ENOENT failure. Recurrence observed: the deploy pipeline itself appears to regenerate the stray lock file during its build-detection probe, then trips over it. Local removal alone may not fix it; if the same npm error recurs on a clean repo, it is a platform-side detection issue (support escalation). Dockerfile: multi-stage Maven build, non-root user, respects platform port variable, runs on 8080. Keep the repo free of stray Node files.
- Deployment still pending success; user advised to retry after another stray-lock removal.

## Open questions & assumptions

- Gemini contextual analysis: key configured but not wired into the scan pipeline; intended for ambiguous payment requests only — self-contained next step.
- Community Reports and research pages need review/upgrade eventually.
- Deployment success not yet confirmed; if npm ENOENT recurs despite a clean repo, escalate to platform support as a build-detection bug.
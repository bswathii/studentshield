# StudentShield — Technology Stack, APIs, Objectives & Methodology Report

**Project:** StudentShield — Multi-Signal Opportunity Intelligence System for Fraudulent Internship and Job Detection
**Report date:** 20 December 2026
**Application version:** 1.0.0-SNAPSHOT

---

## 1. Project Objectives

1. **Protect Indian students from recruitment fraud.** Detect fraudulent internships, jobs, and courses targeting tertiary students — covering advance-fee extortion, task-based Ponzi schemes, enterprise brand impersonation (typosquatting), credential/PII harvesting, and certificate mills/ghost internships.
2. **Verify, don't just guess.** Verify the opportunity, the organisation, and the recruiter/payment channel separately using live external evidence (Google Safe Browsing, domain registration records, DNS mail records) instead of relying on text classification alone.
3. **Explain every verdict.** Produce a human-readable evidence trail: each triggered rule cites the exact text snippet that fired it, and every external check carries an explicit status (Verified / Warning / High risk / Not checked / Source unavailable).
4. **Never punish missing evidence.** An unavailable check is reported as "unknown, not proof either way" — a failed lookup is never treated as fraud.
5. **Avoid false alarms on legitimate startups.** Suppress false positives from genuine early-stage companies that use public webmail (Gmail) or free hosting, via a credibility dampener.
6. **Keep risk reporting honest.** The risk score is always labelled an **illustrative risk index**, never a probability of fraud.
7. **Zero-cost, quota-friendly operation.** Use only free/public APIs, cache every external lookup, and cap AI usage to at most one conditional call per scan.
8. **Survive restarts and deployments.** Persist every scan with its full evidence so results can be reopened later without re-calling any external API.

---

## 2. Technology Stack

| Layer | Technology | Version | Role |
|---|---|---|---|
| Language | Java | 17 (LTS) | Core application language |
| Application framework | Spring Boot | 3.2.5 | Web server, dependency injection, configuration |
| Web layer | Spring Web (spring-boot-starter-web) | managed by Boot 3.2.5 | REST API + page routing |
| UI templating | Thymeleaf (spring-boot-starter-thymeleaf) | managed by Boot 3.2.5 | Server-rendered pages (scanner, result dashboard, community, research) |
| Input validation | Spring Validation (spring-boot-starter-validation) | managed by Boot 3.2.5 | Request-body validation at API boundary |
| Data persistence | Spring Data JPA + Hibernate (managed by Boot 3.2.5) | managed by Boot 3.2.5 | Object persistence and schema management |
| Database | H2 (file-backed: `jdbc:h2:file:./data/studentshield_db`) | managed by Boot 3.2.5 | Durable scan/evidence storage; survives restarts; ships inside the container image |
| Caching | Caffeine | 3.1.8 | In-memory TTL caches for Safe Browsing (1 h), RDAP (24 h), DNS (6 h) lookups — protects API quotas |
| JSON | Jackson (jackson-databind + jsr310) | managed by Boot 3.2.5 | ML model file loading, API request/response serialisation, RDAP parsing |
| API documentation | springdoc-openapi + Swagger UI | 2.5.0 | Self-documenting REST API at `/swagger-ui.html` |
| Build tool | Apache Maven | 3.9.6 (build image) | Compilation, testing, packaging into an executable jar |
| Container runtime | Docker, multi-stage build | Maven `3.9.6-eclipse-temurin-17-alpine` build → `eclipse-temurin:17-jre-alpine` runtime | Production image; non-root user; honours platform `PORT` (default 8080) |
| Testing | JUnit 5 + Spring Test (spring-boot-starter-test) | managed by Boot 3.2.5 | 25 automated tests across ML, rules, payment, risk aggregation, and domain verification |
| Machine learning | Custom pure-Java TF-IDF + Logistic Regression inference | in-house | Loads trained weights from `model_weights.json`; no Python/native dependency at runtime; <1 ms inference |
| Frontend styling | Shared CSS design system (`studentshield.css`) | in-house | Deep-navy/teal evidence-dashboard identity, responsive, accessible focus states, reduced-motion support |

### Version currency statement

The stack deliberately runs on the **current-generation stable releases of each technology**: Java 17 LTS, the Spring Boot 3.2.x production line, Caffeine 3.1.x, springdoc 2.5.x (OpenAPI 3), and Maven 3.9.x. These are the newest versions that preserve long-term-support stability and proven compatibility with each other for a security-critical application. Training scripts (Python) and runtime were kept decoupled by design, so the deployed system carries no Python dependency. Newer point releases of some components exist upstream; the project pins these specific stable versions deliberately for reproducible, audit-friendly builds — the architecture (standard Spring Boot + Maven) allows in-place upgrades of any component without redesign.

---

## 3. External APIs & Integrations

| API / Source | Protocol & Endpoint | Purpose | Status semantics | Caching & limits |
|---|---|---|---|---|
| **Google Safe Browsing** | REST — `POST https://safebrowsing.googleapis.com/v4/threatMatches:find` (v4, documented protocol; checks MALWARE, SOCIAL_ENGINEERING, UNWANTED_SOFTWARE, POTENTIALLY_HARMFUL_APPLICATION) | Confirms whether the opportunity URL is a known threat. A confirmed match **forces the final risk index to 100 and can never be damped** — the safety-critical invariant. | `MATCH`, `NO_MATCH`, `NOT_CHECKED` (disabled/no key), `UNAVAILABLE`, `ERROR` | 1-hour cache to conserve daily quota; SSRF guard blocks private/internal addresses; 3 s connect / 4 s read timeouts |
| **ICANN RDAP — domain age** | REST — `https://rdap.verisign.com/com/v1/domain/`, `…/net/v1/domain/`, `https://registry.in/rdap/domain/`, fallback `https://rdap.org/domain/` | Real domain registration date from the authoritative registry; computes true domain age in days. Replaces the earlier heuristic estimate. | `VERIFIED`, `NOT_CHECKED`, `UNAVAILABLE` (failure results are not cached) | 24-hour cache; per-TLD endpoint routing with generic fallback |
| **DNS MX lookup** | JNDI DNS queries via `com.sun.jndi.dns.DnsContextFactory` against public resolvers `dns://8.8.8.8` and `dns://1.1.1.1` | Determines whether the recruiter's domain can actually receive email (`HAS_MX` / `NO_MX`). Known corporate domains still count as valid mail domains when DNS probing itself is unavailable. | `HAS_MX`, `NO_MX`, `UNKNOWN` | 6-hour cache |
| **Google Gemini (contextual analysis)** | Configured via `GEMINI_MODEL` (default `gemini-2.0-flash`), gated by `GEMINI_ENABLED` | Reserved for ambiguous payment requests only: at most **one call per scan**, input capped at ~2,500 characters. Configured but not yet wired into the scan pipeline — self-contained next step. | Disabled by default | Conditional invocation; caching planned alongside wiring |
| **Corporate domain registry** | In-house curated list of 50+ major Indian employers | Levenshtein distance ≤ 2 typosquat detection and corporate-email alignment scoring | Deterministic | In-memory, zero network cost |
| **Disposable email detector** | In-house rule set | Flags recruiter addresses on throwaway mail providers | Deterministic | In-memory, zero network cost |

**API hygiene commitments honoured:** no paid APIs; every outbound call is cached; lookups are skipped entirely when a cached result exists; API keys are supplied only through environment variables (`SAFE_BROWSING_API_KEY`, `GEMINI_API_KEY`) and never appear in code, templates, or the repository.

---

## 4. Methodology

### 4.1 Detection pipeline (four weighted tiers)

Every scan runs four independent analyses; their scores are aggregated into one final risk index:

```
S_raw = 0.25 × ML + 0.35 × Rules + 0.20 × Domain + 0.20 × Payment
```

1. **Tier 1 — ML text classifier (25 %).** Calibrated TF-IDF (800 unigram/bigram features, sublinear TF scaling, smoothed IDF) feeding a regularised logistic regression. Trained offline on a curated, class-balanced dataset of 2,000 Indian opportunity samples; weights exported to `model_weights.json` and inferred in pure Java.
2. **Tier 2 — Explainable rule engine (35 %).** Thirty deterministic rules (R01–R30) evaluated with bounded character windows (ReDoS-safe). Rules extract an in-context quoted snippet as evidence. Four rules (R17 new domain, R18 missing MX, R20 registrant mismatch, R23 redirect hijack) are driven exclusively by real Tier-3 verification results.
3. **Tier 3 — Domain & reputation intelligence (20 %).** Real network verification: RDAP domain age, DNS MX validation, Safe Browsing threat lookup, Levenshtein typosquat detection, free-hosting detection.
4. **Tier 4 — Indian payment analysis (20 %).** Extracts NPCI UPI handles across all major PSPs (`@okaxis`, `@paytm`, `@ybl`, `@ibl`, `@axl`, `@okhdfcbank`), personal payment numbers, and crypto addresses from the opportunity text.

### 4.2 Aggregation, overrides, and fairness controls

- **Deterministic override:** if any critical rule fires (mandatory registration fee, laptop deposit, UPI demand, OTP solicitation), the final score is raised to at least 75.
- **Credibility dampener:** a verified, long-lived (≥ 730 days) corporate domain with matching email and no fees has its score reduced ×0.60 — suppressing false positives on legitimate startups.
- **Safety invariant:** a confirmed Safe Browsing threat forces the index to 100 and is exempt from the dampener.
- **Negation handling:** phrases like "no registration fee" or "optional certificate fee" are detected by a shared negation detector in both the rule engine and the payment engine, so honest offers are not flagged.
- **Verdict thresholds:** SAFE (index < 30), UNVERIFIED (30–59), LIKELY_SCAM (60–100).

### 4.3 Evidence handling and persistence

- Every check is saved with the scan: Safe Browsing status/threat type, RDAP status and domain age, MX status, triggered rules with quoted evidence, and payment findings.
- Reopening an old scan renders the original evidence immediately — **no external API is re-called**.
- Explicit status semantics across the dashboard: **Verified / Warning / High risk / Not checked / Source unavailable** — unavailable sources are shown as unknown, never as green/verified.
- File-backed H2 database stores all scans, so evidence survives application restarts and ships inside the container image.

### 4.4 Evaluation methodology

- **Dataset:** 2,000 curated Indian opportunity samples (1,600 train / 400 holdout; 50 % genuine, 50 % fraud spanning all five attack archetypes).
- **Four-way ablation on the holdout set:** ML-only (F1 1.0000), rules-only (F1 0.9852), domain+payment-only (F1 0.9756), full ensemble (Precision 0.9692, Recall 0.9450, **F1 0.9570, PR-AUC 0.9915**, accuracy 95.8 %).
- **Regression tests:** 25 automated tests (up from a 17 baseline) covering ML inference, rule triggering, negation handling, payment analysis, risk aggregation, and domain verification — including a test that Safe Browsing disabled yields `NOT_CHECKED` rather than a false green.

### 4.5 Verification of operational correctness

- **Restart test executed for real:** a scan was created, the application was fully stopped and restarted, and the same scan was reopened with every evidence field intact.
- **Protocol validation:** Google Safe Browsing v4 `threatMatches:find` was verified working with the configured key (confirmed MALWARE match on Google's own test URL); the v5 search API was rejected by the key and therefore not used.
- **Frontend verified live:** scanner page, stylesheet, and saved-scan dashboard all render correctly on desktop and mobile.

---

## 5. Deployment & Operations

- **Build:** Maven packages a runnable Spring Boot jar; Docker multi-stage build compiles it and ships a slim JRE runtime (~100 MB-class image) running as a non-root user.
- **Hosting path:** the application deploys from the GitHub repository (`bswathii/studentshield`) via Docker to any Docker-capable host; a Render Blueprint (`render.yaml`) is included — Docker runtime, free plan, health check on `/`, 384 MB heap cap. (Bolt hosting supports JavaScript apps only, so external Docker hosting is the supported path.)
- **Configuration via environment:** `SAFE_BROWSING_API_KEY`, `SAFE_BROWSING_ENABLED`, `GEMINI_API_KEY`, `GEMINI_ENABLED`, `GEMINI_MODEL`, `PORT`.
- **API surface:** Swagger UI at `/swagger-ui.html`, OpenAPI 3 spec at `/v3/api-docs`.
- **Data durability:** H2 file database at `./data/studentshield_db` inside the container volume; scans, triggered rules, and evidence persist across restarts.

---

## 6. Known Limitations (stated honestly)

- Gemini contextual analysis is configured but not yet wired into the scan pipeline.
- Safe Browsing, RDAP, and DNS checks are unavailable as "unknown" rather than hidden when their sources fail — by design, at the cost of occasional incomplete evidence rows.
- The Docker build does not yet use the Maven mirror, so a registry rate-limit can fail a first-time build; a retry clears it.
- Community Reports and Research pages still use the original layout and are queued for the shared design-system refresh.

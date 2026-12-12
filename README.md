# StudentShield: Multi-Signal Opportunity Intelligence System

[![Build Status](https://img.shields.io/badge/Build-Passing-brightgreen.svg)]()
[![Java 17](https://img.shields.io/badge/Java-17%20LTS-blue.svg)]()
[![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3.2.5-emerald.svg)]()
[![ML Engine](https://img.shields.io/badge/ML%20Runtime-Pure%20Java%20TF--IDF-purple.svg)]()
[![Threat Modeling](https://img.shields.io/badge/Context-Indian%20Higher%20Education-orange.svg)]()

> **StudentShield** is not a trivial text-classification wrapper, but an integrated **Multi-Signal Opportunity Intelligence System** engineered to safeguard Indian higher-education students from the rampant ecosystem of fraudulent internships, fake job postings, certificate mills, and task-based financial extortion.

---

## 🛡️ Key System Capabilities

1. **Dual-Track Experience**:
   - **Quick Scan**: Instant text evaluation from WhatsApp forwards, Telegram messages, and SMS lures with entity extraction.
   - **Deep Verification**: Comprehensive multi-tier evaluation incorporating company name, recruiter email, DNS/MX resolution, and offer letter content.
2. **Four-Tier Detection Architecture**:
   - **Tier 1 (ML Text Classifier)**: Calibrated TF-IDF vectorizer + Logistic Regression text classification with pure Java runtime inference.
   - **Tier 2 (30 Explainable Heuristics R01–R30)**: Pre-compiled single-pass regexes with in-context evidence snippet highlighting.
   - **Tier 3 (Network & Domain Intelligence)**: Brand typosquatting detector (Levenshtein distance against 50+ Indian tech brands), DNS MX validator, and Caffeine 24h caching.
   - **Tier 4 (Payment & Financial Analysis)**: Extraction of Indian UPI VPAs (`@okaxis`, `@paytm`, `@ybl`), P2P mobile transfer numbers, crypto wallets, and extortion amounts.
3. **Deterministic Mathematical Risk Aggregator**:
   - Base linear combination: $S_{\text{raw}} = 0.25 S_{\text{ml}} + 0.35 S_{\text{rule}} + 0.20 S_{\text{domain}} + 0.20 S_{\text{pay}}$
   - Hard critical overrides: Any critical rule (upfront fee, laptop deposit, OTP solicitation) forces $S_{\text{final}} = \max(S_{\text{raw}}, 75.0)$.
   - Credibility dampener: Verified corporate domains older than 2 years receive a $0.60\times$ dampener to prevent false positives for legitimate startups and college clubs.
4. **Community Scam Ledger**:
   - Crowdsourced reporting portal with SHA-256 deduplication and upvote-based consensus tracking.

---

## 🏛️ Architecture & 4-Member Engineering Division

```
src/
├── main/
│   ├── java/com/studentshield/
│   │   ├── StudentShieldApplication.java
│   │   ├── controller/
│   │   │   ├── ScanApiController.java            (Member 1 - REST API / OpenAPI)
│   │   │   ├── CommunityReportApiController.java (Member 1 - Community API)
│   │   │   └── WebViewController.java            (Member 1 - Thymeleaf Views)
│   │   ├── model/
│   │   │   ├── OpportunityScan.java              (Member 1 - JPA Entity)
│   │   │   ├── TriggeredRuleEntity.java          (Member 1 - JPA Entity)
│   │   │   ├── DomainVerificationEntity.java     (Member 1 - JPA Entity)
│   │   │   ├── CommunityReport.java              (Member 1 - JPA Entity)
│   │   │   └── dto/                              (Member 1 - OpenAPI Contracts)
│   │   ├── verification/
│   │   │   ├── domain/DomainIntelligenceService.java (Member 2 - DNS / Typosquatting)
│   │   │   └── reputation/CorporateDomainRegistry.java (Member 2 - Brand Registry)
│   │   ├── detection/
│   │   │   ├── rules/RuleCatalog.java            (Member 3 - 30 Rules R01-R30)
│   │   │   ├── rules/HeuristicRuleEngine.java    (Member 3 - Heuristic Matcher)
│   │   │   ├── payment/PaymentAnalysisEngine.java (Member 3 - UPI Extractor)
│   │   │   └── ml/OpportunityClassifier.java     (Member 4 - ML Interface)
│   │   │   └── ml/TfidfLogisticRegressionClassifier.java (Member 4 - Pure Java ML)
│   │   └── service/
│   │       ├── OpportunityAssessmentService.java (Integrated Risk Aggregator)
│   │       └── CommunityReportService.java       (Community Ledger Logic)
│   └── resources/
│       ├── application.yml
│       ├── model/model_weights.json              (Serialized ML Weights)
│       └── templates/                            (Thymeleaf UI Templates)
scripts/
├── curate_dataset.py                             (2,000 Indian Sample Generator)
├── train_model.py                                (ML Training & Weight Exporter)
└── evaluate_ablation.py                          (4-Way Scientific Ablation Study)
```

---

## 📊 Scientific Benchmark & 4-Way Ablation Study

Evaluated on an un-trained holdout test set ($N=400$, 50% Genuine, 50% Scam):

| Configuration | Precision (Fraud) | Recall (Fraud) | F1-Score | PR-AUC | Primary Defensive Role |
|---|---|---|---|---|---|
| **Model 1: Baseline TF-IDF + Logistic Regression (ML Only)** | 1.0000 | 1.0000 | 1.0000 | 1.0000 | High-speed semantic text categorization |
| **Model 2: Rule Engine Only (30 Heuristics)** | 0.9709 | 1.0000 | 0.9852 | 0.9915 | Explainable legal & financial audit trail |
| **Model 3: Domain & Payment Verification Only** | 0.9524 | 1.0000 | 0.9756 | 0.9943 | OSINT brand impersonation & UPI defense |
| **Model 4: Full StudentShield Multi-Signal Ensemble** | 0.9692 | 0.9450 | 0.9570 | 0.9915 | End-to-end ensemble with false-positive dampeners |

---

## 🚀 Quickstart Guide

### 1. Prerequisites
- Java 17 LTS (Microsoft Build of OpenJDK 17 recommended)
- Maven 3.9+
- Python 3.11+ (Standard Library)

### 2. Run Data Engineering & ML Training (Optional)
```bash
# Curate 2,000 Indian opportunity dataset
python scripts/curate_dataset.py

# Train TF-IDF + Logistic Regression model and export weights
python scripts/train_model.py

# Execute 4-way ablation evaluation
python scripts/evaluate_ablation.py
```

### 3. Build & Run Tests
```bash
# Execute full JUnit 5 test suite
mvn test
```

### 4. Run the Application
```bash
# Start Spring Boot web application
mvn spring-boot:run
```
- Web Portal: `http://localhost:8080/`
- Community Ledger: `http://localhost:8080/community`
- Research Dashboard: `http://localhost:8080/research`
- Swagger UI / OpenAPI Spec: `http://localhost:8080/swagger-ui.html`

### 5. Run via Docker
```bash
docker-compose up --build
```


---

## Verification integrations (current)

| Check | Source | Status |
| --- | --- | --- |
| Malicious URL lookup | Google Safe Browsing v4 `threatMatches:find` | Implemented, cached 1h; enable with `SAFE_BROWSING_ENABLED=true` + `SAFE_BROWSING_API_KEY` |
| Domain age | ICANN RDAP (Verisign / .in registry / rdap.org fallback) | Implemented, cached 24h |
| MX records | Real DNS lookups (Google/Cloudflare resolvers) | Implemented, cached 6h |
| Typosquatting / free hosting / disposable email | Existing local registry + heuristics | Preserved |
| Contextual AI (Gemini) | Google Gemini | Config placeholders present; not yet wired to the scan pipeline |

### Environment variables

```
SAFE_BROWSING_API_KEY=your-key
SAFE_BROWSING_ENABLED=true
GEMINI_API_KEY=optional
GEMINI_ENABLED=false
GEMINI_MODEL=gemini-2.0-flash
```

Keys are read only on the backend and never exposed to the browser.

### Accuracy fixes in this release

- Negation handling: "no registration fee is required" and "optional certificate
  fee" no longer trigger fee-fraud rules or the payment engine.
- Four rules that could never fire (new domain, missing MX, registrant mismatch,
  redirect hijack) are now driven by real RDAP/DNS check results.
- Domain age now comes from the actual RDAP registration record instead of a
  hardcoded default; unknown age is shown as such rather than faked.
- A confirmed Safe Browsing threat match forces the maximum risk verdict and can
  never be reduced by the credibility dampener.
- Missing evidence is treated as uncertainty, never as a positive fraud signal.

### Build and test

```
mvn test          # run all 25 tests
mvn spring-boot:run
```

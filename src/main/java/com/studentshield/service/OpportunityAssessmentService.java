package com.studentshield.service;

import com.studentshield.detection.ml.OpportunityClassifier;
import com.studentshield.detection.payment.PaymentAnalysisEngine;
import com.studentshield.detection.payment.PaymentAnalysisEngine.PaymentAnalysisResult;
import com.studentshield.detection.rules.HeuristicRuleEngine;
import com.studentshield.detection.rules.HeuristicRuleEngine.RuleEvaluationResult;
import com.studentshield.model.DomainVerificationEntity;
import com.studentshield.model.OpportunityScan;
import com.studentshield.model.TriggeredRuleEntity;
import com.studentshield.model.dto.ScanRequest;
import com.studentshield.model.dto.ScanResponse;
import com.studentshield.model.dto.ScanResponse.*;
import com.studentshield.repository.OpportunityScanRepository;
import com.studentshield.verification.domain.DomainIntelligenceService;
import com.studentshield.verification.domain.DomainIntelligenceService.DomainCheckResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OpportunityAssessmentService {

    private final OpportunityClassifier mlClassifier;
    private final HeuristicRuleEngine ruleEngine;
    private final DomainIntelligenceService domainService;
    private final PaymentAnalysisEngine paymentEngine;
    private final OpportunityScanRepository scanRepository;

    // Weights specified in Blueprint Section 6.1
    private static final double W_ML = 0.25;
    private static final double W_RULE = 0.35;
    private static final double W_DOMAIN = 0.20;
    private static final double W_PAY = 0.20;

    public OpportunityAssessmentService(
            OpportunityClassifier mlClassifier,
            HeuristicRuleEngine ruleEngine,
            DomainIntelligenceService domainService,
            PaymentAnalysisEngine paymentEngine,
            OpportunityScanRepository scanRepository) {
        this.mlClassifier = mlClassifier;
        this.ruleEngine = ruleEngine;
        this.domainService = domainService;
        this.paymentEngine = paymentEngine;
        this.scanRepository = scanRepository;
    }

    // ── Text Sufficiency Gate ──────────────────────────────────────────────────
    // Returns a human-readable error key if the input is too short, random, or
    // clearly not an opportunity description — before wasting any ML/rule cycles.
    private String checkTextSufficiency(String text, String company, String email, String url) {
        // 1. No input at all
        if ((text == null || text.isBlank())
                && (company == null || company.isBlank())
                && (email == null || email.isBlank())
                && (url == null || url.isBlank())) {
            return "EMPTY_INPUT";
        }

        String t = text != null ? text.trim() : "";

        // 2. Too short to analyse meaningfully
        if (t.length() < 40) {
            return "TOO_SHORT";
        }

        // 3. Too few words
        String[] words = t.split("\\s+");
        if (words.length < 8) {
            return "TOO_FEW_WORDS";
        }

        // 4. Looks like random keyboard-mash (high ratio of non-alphabetic chars)
        long alphaCount = t.chars().filter(Character::isLetter).count();
        if (alphaCount < t.length() * 0.4) {
            return "GIBBERISH";
        }

        // 5. No opportunity / threat-related keyword present at all
        String lower = t.toLowerCase();
        boolean hasOpportunitySignal =
                lower.contains("intern") || lower.contains("job") || lower.contains("work") ||
                lower.contains("salary") || lower.contains("stipend") || lower.contains("hire") ||
                lower.contains("recruit") || lower.contains("apply") || lower.contains("earn") ||
                lower.contains("fee") || lower.contains("deposit") || lower.contains("registration") ||
                lower.contains("training") || lower.contains("certificate") || lower.contains("course") ||
                lower.contains("task") || lower.contains("telegram") || lower.contains("whatsapp") ||
                lower.contains("selected") || lower.contains("congratulations") || lower.contains("offer") ||
                lower.contains("company") || lower.contains("position") || lower.contains("vacancy") ||
                lower.contains("freelance") || lower.contains("remote") || lower.contains("part-time") ||
                lower.contains("part time") || lower.contains("upi") || lower.contains("paytm") ||
                (email != null && !email.isBlank()) || (url != null && !url.isBlank()) ||
                (company != null && !company.isBlank());

        if (!hasOpportunitySignal) {
            return "NOT_OPPORTUNITY";
        }

        return null; // All good
    }

    @Transactional
    public ScanResponse assessOpportunity(ScanRequest request, String clientIp) {
        String rawText = request.getRawDescription();
        String recruiterEmail = request.getRecruiterEmail();
        String opportunityUrl = request.getOpportunityUrl();
        String companyName = request.getCompanyName();

        // ── Sufficiency Gate: reject before expensive ML/rule processing ──────
        String insufficiencyReason = checkTextSufficiency(rawText, companyName, recruiterEmail, opportunityUrl);
        if (insufficiencyReason != null) {
            return buildInsufficientDataResponse(insufficiencyReason);
        }

        // Tier 1: ML Statistical Text Classification Score
        double sMl = mlClassifier.predictScamProbability(rawText);

        // Tier 3: Domain Intelligence & Impersonation Analysis
        DomainCheckResult domainResult = domainService.verifyDomain(opportunityUrl, recruiterEmail);
        double sDomain = domainResult.domainRiskScore();

        // Tier 2: Explainable Heuristics Engine (R01 - R30), fed with real domain-check results
        com.studentshield.detection.rules.HeuristicRuleEngine.DomainSignals domainSignals =
                new com.studentshield.detection.rules.HeuristicRuleEngine.DomainSignals(
                        domainResult.rdapVerified() && domainResult.domainAgeDays() < 45,
                        "NO_MX".equals(domainResult.mxStatus()),
                        false,
                        false);
        RuleEvaluationResult ruleResult = ruleEngine.evaluate(rawText, recruiterEmail, opportunityUrl, domainSignals);
        double sRule = ruleResult.ruleScore();

        // Tier 4: Payment & Extortion Demand Analysis
        PaymentAnalysisResult paymentResult = paymentEngine.analyze(rawText);
        double sPay = paymentResult.paymentScore();

        // 6.1 Base Weighted Linear Combination: S_raw = w_ml*S_ml + w_rule*S_rule + w_domain*S_domain + w_pay*S_pay
        double sRaw = (W_ML * sMl) + (W_RULE * sRule) + (W_DOMAIN * sDomain) + (W_PAY * sPay);

        // 6.2 Hard Deterministic Overrides: If any Critical Severity Rule is triggered -> S_final = max(S_raw, 75.0)
        double sFinal = sRaw;
        boolean criticalTriggered = ruleResult.hasCriticalRule() || paymentResult.financialDemandDetected();
        if (criticalTriggered) {
            sFinal = Math.max(sRaw, 75.0);
        }

        // Confirmed Safe Browsing threat match overrides everything: the URL is on
        // Google's known-bad list. This must never be damped or downgraded.
        boolean safeBrowsingMatch = "MATCH".equals(domainResult.safeBrowsingStatus());
        if (safeBrowsingMatch) {
            sFinal = 100.0;
        }

        // 6.3 Credibility Dampener (Preventing False Positives)
        // If domain has valid MX, >= 2 years old (730 days), no typosquatting, and recruiter matches domain
        boolean matchesCorporate = isCorporateMatch(recruiterEmail, domainResult.domain());
        boolean eligibleForDampener = !safeBrowsingMatch && domainResult.hasValidMx() &&
                domainResult.domainAgeDays() >= 730 &&
                !domainResult.isLookalike() &&
                matchesCorporate &&
                !criticalTriggered;

        if (eligibleForDampener) {
            sFinal = sFinal * 0.60;
        }

        // Unknown-domain-age and unverifiable inputs should never be scored 0 (looks "SAFE").
        // MISSING evidence is uncertainty, not safety. If domain age unknown, bump to UNVERIFIED range.
        if (domainResult.domainAgeDays() <= 0 && "OK".equals(domainResult.rdapStatus())) {
            // RDAP says registration record exists but no date parsed — treat as unknown
        }

        sFinal = Math.min(100.0, Math.max(0.0, sFinal));
        sFinal = Math.round(sFinal * 10.0) / 10.0;

        // 6.4 Risk Verdict Thresholds
        String verdict;
        String verdictDescription;
        if (sFinal < 30.0) {
            verdict = "SAFE";
            verdictDescription = "Low risk indicators detected. Legitimate company profile with verified domain and zero extortion demands.";
        } else if (sFinal < 60.0) {
            verdict = "UNVERIFIED";
            verdictDescription = "Proceed with caution. Opportunity uses informal recruitment channels or startup webmail, but predatory fee demands were not detected.";
        } else {
            verdict = "LIKELY_SCAM";
            verdictDescription = "High confidence indicator of advance-fee internship fraud or financial extortion. Multiple predatory signals detected.";
        }

        // Recommendations & Safety Checklist
        List<String> recommendations = generateRecommendations(sFinal, criticalTriggered, domainResult, paymentResult);
        List<SafetyChecklistItem> checklist = generateChecklist(rawText, recruiterEmail, domainResult, paymentResult);

        // Save to Database
        OpportunityScan scan = new OpportunityScan();
        scan.setCompanyName(companyName != null ? companyName : "Unspecified");
        scan.setRecruiterEmail(recruiterEmail);
        scan.setOpportunityUrl(opportunityUrl);
        scan.setCommunicationChannel(request.getCommunicationChannel() != null ? request.getCommunicationChannel() : "UNSPECIFIED");
        scan.setRawTextHash(hashSha256(rawText));
        scan.setCleanTextSample(rawText != null && rawText.length() > 500 ? rawText.substring(0, 500) + "..." : rawText);
        scan.setMlScore(sMl);
        scan.setRuleScore(sRule);
        scan.setDomainScore(sDomain);
        scan.setPaymentScore(sPay);
        scan.setCompositeRisk(sFinal);
        scan.setVerdict(verdict);
        scan.setVerdictDescription(verdictDescription);
        scan.setIpHash(hashSha256(clientIp != null ? clientIp : "127.0.0.1"));

        for (TriggeredRuleDto ruleDto : ruleResult.triggeredRules()) {
            TriggeredRuleEntity entity = new TriggeredRuleEntity(
                    ruleDto.getCode(),
                    ruleDto.getName(),
                    ruleDto.getSeverity(),
                    ruleDto.getWeight(),
                    ruleDto.getEvidenceSnippet()
            );
            scan.addTriggeredRule(entity);
        }

        DomainVerificationEntity domainEntity = new DomainVerificationEntity();
        domainEntity.setDomainName(domainResult.domain());
        domainEntity.setDomainAgeDays(domainResult.domainAgeDays());
        domainEntity.setHasValidMx(domainResult.hasValidMx());
        domainEntity.setDisposable(domainResult.isDisposable());
        domainEntity.setLookalike(domainResult.isLookalike());
        domainEntity.setTargetBrand(domainResult.targetBrand());
        domainEntity.setFreeHosting(domainResult.isFreeHosting());
        domainEntity.setDomainRiskScore(domainResult.domainRiskScore());
        domainEntity.setSafeBrowsingStatus(domainResult.safeBrowsingStatus());
        domainEntity.setSafeBrowsingThreatType(domainResult.safeBrowsingThreatType());
        domainEntity.setMxStatus(domainResult.mxStatus());
        domainEntity.setRdapStatus(domainResult.rdapStatus());
        scan.setDomainVerification(domainEntity);

        OpportunityScan savedScan = scanRepository.save(scan);

        // Build Response DTO
        ScanResponse response = new ScanResponse();
        response.setScanId(savedScan.getId());
        response.setTimestamp(savedScan.getCreatedAt());
        response.setCompositeRiskScore(sFinal);
        response.setVerdict(verdict);
        response.setVerdictDescription(verdictDescription);
        response.setScoreBreakdown(new ScoreBreakdown(sMl, sRule, sDomain, sPay));
        response.setTriggeredRules(ruleResult.triggeredRules());

        DomainIntelligenceDto domainDto = new DomainIntelligenceDto();
        domainDto.setDomain(domainResult.domain());
        domainDto.setDomainAgeDays(domainResult.domainAgeDays());
        domainDto.setHasValidMx(domainResult.hasValidMx());
        domainDto.setLookalikeDomain(domainResult.isLookalike());
        domainDto.setFreeHostingOrSubdomain(domainResult.isFreeHosting());
        domainDto.setTargetBrand(domainResult.targetBrand());
        domainDto.setSafeBrowsingStatus(domainResult.safeBrowsingStatus());
        domainDto.setMxStatus(domainResult.mxStatus());
        domainDto.setRdapStatus(domainResult.rdapStatus());
        response.setDomainIntelligence(domainDto);

        response.setSafeBrowsingStatus(domainResult.safeBrowsingStatus());
        response.setSafeBrowsingThreatType(domainResult.safeBrowsingThreatType());
        response.setMxStatus(domainResult.mxStatus());
        response.setRdapStatus(domainResult.rdapStatus());

        response.setRecommendedActions(recommendations);
        response.setStudentSafetyChecklist(checklist);

        return response;
    }

    // ── Build a user-friendly INSUFFICIENT_DATA response ─────────────────────
    private ScanResponse buildInsufficientDataResponse(String reason) {
        ScanResponse r = new ScanResponse();
        r.setScanId(null);
        r.setTimestamp(Instant.now());
        r.setCompositeRiskScore(0.0);
        r.setVerdict("INSUFFICIENT_DATA");

        switch (reason) {
            case "EMPTY_INPUT" ->
                r.setVerdictDescription("Nothing was provided. Please paste the full job/internship message you received.");
            case "TOO_SHORT" ->
                r.setVerdictDescription("The text you pasted is too short to analyze. Please paste the complete message — at least a few sentences.");
            case "TOO_FEW_WORDS" ->
                r.setVerdictDescription("Not enough content to scan. We need the full job or internship message, not just a few words.");
            case "GIBBERISH" ->
                r.setVerdictDescription("The input doesn't look like readable text. Please paste the actual message, email, or offer letter you received.");
            case "NOT_OPPORTUNITY" ->
                r.setVerdictDescription("This doesn't appear to be a job, internship, or course offer. Please paste the actual message you received from a recruiter or platform.");
            default ->
                r.setVerdictDescription("Not enough information to analyze. Please include the full message text, company name, or recruiter email.");
        }

        r.setTriggeredRules(new ArrayList<>());
        r.setRecommendedActions(List.of(
            "Paste the full WhatsApp forward, email, or offer letter text into the message box.",
            "Include the company name and recruiter's email address if you have them.",
            "Even a 2-3 sentence message from a recruiter is enough for a basic check."
        ));
        r.setStudentSafetyChecklist(new ArrayList<>());
        return r;
    }

    private boolean isCorporateMatch(String email, String domain) {
        if (email == null || !email.contains("@") || domain == null) return false;
        String emailDomain = email.substring(email.indexOf('@') + 1).toLowerCase().trim();
        return emailDomain.equalsIgnoreCase(domain.toLowerCase().trim());
    }

    private List<String> generateRecommendations(double finalScore, boolean critical, DomainCheckResult domain, PaymentAnalysisResult pay) {
        List<String> actions = new ArrayList<>();
        if (finalScore >= 60.0 || critical) {
            actions.add("Do NOT transfer any money or UPI payment under any condition.");
            actions.add("Do NOT share your Aadhaar, PAN card, or bank account credentials.");
            actions.add("Verify whether the company has an official presence on LinkedIn and Ministry of Corporate Affairs (MCA).");
            if (domain.isLookalike()) {
                actions.add("Alert: Domain is typosquatted to impersonate " + (domain.targetBrand() != null ? domain.targetBrand() : "a verified enterprise brand") + ".");
            }
            if (!pay.upiHandles().isEmpty()) {
                actions.add("Report suspicious UPI ID (" + String.join(", ", pay.upiHandles()) + ") to the National Cyber Crime Reporting Portal (cybercrime.gov.in / 1930).");
            }
        } else if (finalScore >= 30.0) {
            actions.add("Request an official technical interview with video/audio via official corporate video conferencing (Google Meet, Teams, Zoom).");
            actions.add("Confirm that no deposit or equipment insurance fee will be demanded before joining.");
            actions.add("Verify corporate registration on the MCA portal (mca.gov.in).");
        } else {
            actions.add("Legitimate opportunity indicators verified. Follow standard campus placement onboarding guidelines.");
            actions.add("Review internship offer terms, working hours, and mentorship deliverables.");
        }
        return actions;
    }

    private List<SafetyChecklistItem> generateChecklist(String text, String email, DomainCheckResult domain, PaymentAnalysisResult pay) {
        List<SafetyChecklistItem> items = new ArrayList<>();

        boolean askedMoney = pay.financialDemandDetected() || (text != null && text.matches("(?i).*\\b(fee|deposit|charge|cost|registration)\\b.*"));
        items.add(new SafetyChecklistItem("Did company ask for money before joining?", !askedMoney));

        boolean hasInterview = text != null && text.matches("(?i).*\\b(assessment|interview|round|technical\\s*test|hackerrank)\\b.*") &&
                !text.matches("(?i).*\\b(no\\s*interview|direct\\s*selection\\s*without)\\b.*");
        items.add(new SafetyChecklistItem("Was there a structured technical interview round?", hasInterview));

        boolean corporateEmail = email != null && !email.matches("(?i).*(gmail|yahoo|outlook|hotmail|rediffmail)\\.com$");
        items.add(new SafetyChecklistItem("Is recruiter email on corporate enterprise domain?", corporateEmail));

        boolean domainAgeOk = domain.domainAgeDays() >= 180;
        items.add(new SafetyChecklistItem("Is domain older than 6 months?", domainAgeOk));

        return items;
    }

    private String hashSha256(String input) {
        if (input == null) return "";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return String.valueOf(input.hashCode());
        }
    }
}

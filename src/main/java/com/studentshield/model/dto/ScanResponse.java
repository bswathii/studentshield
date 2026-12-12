package com.studentshield.model.dto;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ScanResponse {

    private UUID scanId;
    private Instant timestamp;
    private double compositeRiskScore;
    private String verdict;
    private String verdictDescription;
    private ScoreBreakdown scoreBreakdown;
    private List<TriggeredRuleDto> triggeredRules = new ArrayList<>();
    private DomainIntelligenceDto domainIntelligence;
    private List<String> recommendedActions = new ArrayList<>();
    private List<SafetyChecklistItem> studentSafetyChecklist = new ArrayList<>();
    private String safeBrowsingStatus;
    private String safeBrowsingThreatType;
    private String mxStatus;
    private String rdapStatus;

    public String getSafeBrowsingStatus() { return safeBrowsingStatus; }
    public void setSafeBrowsingStatus(String v) { this.safeBrowsingStatus = v; }
    public String getSafeBrowsingThreatType() { return safeBrowsingThreatType; }
    public void setSafeBrowsingThreatType(String v) { this.safeBrowsingThreatType = v; }
    public String getMxStatus() { return mxStatus; }
    public void setMxStatus(String v) { this.mxStatus = v; }
    public String getRdapStatus() { return rdapStatus; }
    public void setRdapStatus(String v) { this.rdapStatus = v; }

    public ScanResponse() {
    }

    public UUID getScanId() {
        return scanId;
    }

    public void setScanId(UUID scanId) {
        this.scanId = scanId;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }

    public double getCompositeRiskScore() {
        return compositeRiskScore;
    }

    public void setCompositeRiskScore(double compositeRiskScore) {
        this.compositeRiskScore = compositeRiskScore;
    }

    public String getVerdict() {
        return verdict;
    }

    public void setVerdict(String verdict) {
        this.verdict = verdict;
    }

    public String getVerdictDescription() {
        return verdictDescription;
    }

    public void setVerdictDescription(String verdictDescription) {
        this.verdictDescription = verdictDescription;
    }

    public ScoreBreakdown getScoreBreakdown() {
        return scoreBreakdown;
    }

    public void setScoreBreakdown(ScoreBreakdown scoreBreakdown) {
        this.scoreBreakdown = scoreBreakdown;
    }

    public List<TriggeredRuleDto> getTriggeredRules() {
        return triggeredRules;
    }

    public void setTriggeredRules(List<TriggeredRuleDto> triggeredRules) {
        this.triggeredRules = triggeredRules;
    }

    public DomainIntelligenceDto getDomainIntelligence() {
        return domainIntelligence;
    }

    public void setDomainIntelligence(DomainIntelligenceDto domainIntelligence) {
        this.domainIntelligence = domainIntelligence;
    }

    public List<String> getRecommendedActions() {
        return recommendedActions;
    }

    public void setRecommendedActions(List<String> recommendedActions) {
        this.recommendedActions = recommendedActions;
    }

    public List<SafetyChecklistItem> getStudentSafetyChecklist() {
        return studentSafetyChecklist;
    }

    public void setStudentSafetyChecklist(List<SafetyChecklistItem> studentSafetyChecklist) {
        this.studentSafetyChecklist = studentSafetyChecklist;
    }

    public static class ScoreBreakdown {
        private double mlTextProbability;
        private double ruleBasedScore;
        private double domainRiskScore;
        private double paymentRiskScore;

        public ScoreBreakdown() {
        }

        public ScoreBreakdown(double mlTextProbability, double ruleBasedScore, double domainRiskScore, double paymentRiskScore) {
            this.mlTextProbability = mlTextProbability;
            this.ruleBasedScore = ruleBasedScore;
            this.domainRiskScore = domainRiskScore;
            this.paymentRiskScore = paymentRiskScore;
        }

        public double getMlTextProbability() {
            return mlTextProbability;
        }

        public void setMlTextProbability(double mlTextProbability) {
            this.mlTextProbability = mlTextProbability;
        }

        public double getRuleBasedScore() {
            return ruleBasedScore;
        }

        public void setRuleBasedScore(double ruleBasedScore) {
            this.ruleBasedScore = ruleBasedScore;
        }

        public double getDomainRiskScore() {
            return domainRiskScore;
        }

        public void setDomainRiskScore(double domainRiskScore) {
            this.domainRiskScore = domainRiskScore;
        }

        public double getPaymentRiskScore() {
            return paymentRiskScore;
        }

        public void setPaymentRiskScore(double paymentRiskScore) {
            this.paymentRiskScore = paymentRiskScore;
        }
    }

    public static class TriggeredRuleDto {
        private String code;
        private String name;
        private String severity;
        private int weight;
        private String evidenceSnippet;

        public TriggeredRuleDto() {
        }

        public TriggeredRuleDto(String code, String name, String severity, int weight, String evidenceSnippet) {
            this.code = code;
            this.name = name;
            this.severity = severity;
            this.weight = weight;
            this.evidenceSnippet = evidenceSnippet;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getSeverity() {
            return severity;
        }

        public void setSeverity(String severity) {
            this.severity = severity;
        }

        public int getWeight() {
            return weight;
        }

        public void setWeight(int weight) {
            this.weight = weight;
        }

        public String getEvidenceSnippet() {
            return evidenceSnippet;
        }

        public void setEvidenceSnippet(String evidenceSnippet) {
            this.evidenceSnippet = evidenceSnippet;
        }
    }

    public static class DomainIntelligenceDto {
        private String domain;
        private int domainAgeDays;
        private boolean hasValidMx;
        private boolean isLookalikeDomain;
        private boolean isFreeHostingOrSubdomain;
        private String targetBrand;
        private String safeBrowsingStatus;
        private String mxStatus;
        private String rdapStatus;

        public String getSafeBrowsingStatus() { return safeBrowsingStatus; }
        public void setSafeBrowsingStatus(String v) { this.safeBrowsingStatus = v; }
        public String getMxStatus() { return mxStatus; }
        public void setMxStatus(String v) { this.mxStatus = v; }
        public String getRdapStatus() { return rdapStatus; }
        public void setRdapStatus(String v) { this.rdapStatus = v; }

        public DomainIntelligenceDto() {
        }

        public String getDomain() {
            return domain;
        }

        public void setDomain(String domain) {
            this.domain = domain;
        }

        public int getDomainAgeDays() {
            return domainAgeDays;
        }

        public void setDomainAgeDays(int domainAgeDays) {
            this.domainAgeDays = domainAgeDays;
        }

        public boolean isHasValidMx() {
            return hasValidMx;
        }

        public void setHasValidMx(boolean hasValidMx) {
            this.hasValidMx = hasValidMx;
        }

        public boolean isLookalikeDomain() {
            return isLookalikeDomain;
        }

        public void setLookalikeDomain(boolean lookalikeDomain) {
            isLookalikeDomain = lookalikeDomain;
        }

        public boolean isFreeHostingOrSubdomain() {
            return isFreeHostingOrSubdomain;
        }

        public void setFreeHostingOrSubdomain(boolean freeHostingOrSubdomain) {
            isFreeHostingOrSubdomain = freeHostingOrSubdomain;
        }

        public String getTargetBrand() {
            return targetBrand;
        }

        public void setTargetBrand(String targetBrand) {
            this.targetBrand = targetBrand;
        }
    }

    public static class SafetyChecklistItem {
        private String check;
        private boolean passed;

        public SafetyChecklistItem() {
        }

        public SafetyChecklistItem(String check, boolean passed) {
            this.check = check;
            this.passed = passed;
        }

        public String getCheck() {
            return check;
        }

        public void setCheck(String check) {
            this.check = check;
        }

        public boolean isPassed() {
            return passed;
        }

        public void setPassed(boolean passed) {
            this.passed = passed;
        }
    }
}

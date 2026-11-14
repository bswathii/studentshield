package com.studentshield.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "opportunity_scan", indexes = {
    @Index(name = "idx_scan_hash", columnList = "raw_text_hash"),
    @Index(name = "idx_scan_created", columnList = "created_at")
})
public class OpportunityScan {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "company_name")
    private String companyName;

    @Column(name = "recruiter_email")
    private String recruiterEmail;

    @Column(name = "opportunity_url", length = 1024)
    private String opportunityUrl;

    @Column(name = "communication_channel")
    private String communicationChannel;

    @Column(name = "raw_text_hash", length = 64)
    private String rawTextHash;

    @Column(name = "clean_text_sample", length = 2048)
    private String cleanTextSample;

    @Column(name = "ml_score")
    private double mlScore;

    @Column(name = "rule_score")
    private double ruleScore;

    @Column(name = "domain_score")
    private double domainScore;

    @Column(name = "payment_score")
    private double paymentScore;

    @Column(name = "composite_risk")
    private double compositeRisk;

    @Column(name = "verdict", length = 32)
    private String verdict;

    @Column(name = "verdict_description", length = 512)
    private String verdictDescription;

    @Column(name = "ip_hash", length = 64)
    private String ipHash;

    @OneToMany(mappedBy = "scan", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<TriggeredRuleEntity> triggeredRules = new ArrayList<>();

    @OneToOne(mappedBy = "scan", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private DomainVerificationEntity domainVerification;

    public OpportunityScan() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getRecruiterEmail() {
        return recruiterEmail;
    }

    public void setRecruiterEmail(String recruiterEmail) {
        this.recruiterEmail = recruiterEmail;
    }

    public String getOpportunityUrl() {
        return opportunityUrl;
    }

    public void setOpportunityUrl(String opportunityUrl) {
        this.opportunityUrl = opportunityUrl;
    }

    public String getCommunicationChannel() {
        return communicationChannel;
    }

    public void setCommunicationChannel(String communicationChannel) {
        this.communicationChannel = communicationChannel;
    }

    public String getRawTextHash() {
        return rawTextHash;
    }

    public void setRawTextHash(String rawTextHash) {
        this.rawTextHash = rawTextHash;
    }

    public String getCleanTextSample() {
        return cleanTextSample;
    }

    public void setCleanTextSample(String cleanTextSample) {
        this.cleanTextSample = cleanTextSample;
    }

    public double getMlScore() {
        return mlScore;
    }

    public void setMlScore(double mlScore) {
        this.mlScore = mlScore;
    }

    public double getRuleScore() {
        return ruleScore;
    }

    public void setRuleScore(double ruleScore) {
        this.ruleScore = ruleScore;
    }

    public double getDomainScore() {
        return domainScore;
    }

    public void setDomainScore(double domainScore) {
        this.domainScore = domainScore;
    }

    public double getPaymentScore() {
        return paymentScore;
    }

    public void setPaymentScore(double paymentScore) {
        this.paymentScore = paymentScore;
    }

    public double getCompositeRisk() {
        return compositeRisk;
    }

    public void setCompositeRisk(double compositeRisk) {
        this.compositeRisk = compositeRisk;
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

    public String getIpHash() {
        return ipHash;
    }

    public void setIpHash(String ipHash) {
        this.ipHash = ipHash;
    }

    public List<TriggeredRuleEntity> getTriggeredRules() {
        return triggeredRules;
    }

    public void setTriggeredRules(List<TriggeredRuleEntity> triggeredRules) {
        this.triggeredRules = triggeredRules;
    }

    public void addTriggeredRule(TriggeredRuleEntity rule) {
        triggeredRules.add(rule);
        rule.setScan(this);
    }

    public DomainVerificationEntity getDomainVerification() {
        return domainVerification;
    }

    public void setDomainVerification(DomainVerificationEntity domainVerification) {
        this.domainVerification = domainVerification;
        if (domainVerification != null) {
            domainVerification.setScan(this);
        }
    }
}

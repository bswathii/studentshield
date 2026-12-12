package com.studentshield.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "domain_verification")
public class DomainVerificationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scan_id")
    @JsonIgnore
    private OpportunityScan scan;

    @Column(name = "domain_name")
    private String domainName;

    @Column(name = "domain_age_days")
    private int domainAgeDays;

    @Column(name = "has_valid_mx")
    private boolean hasValidMx;

    @Column(name = "is_disposable")
    private boolean isDisposable;

    @Column(name = "is_lookalike")
    private boolean isLookalike;

    @Column(name = "target_brand")
    private String targetBrand;

    @Column(name = "is_free_hosting")
    private boolean isFreeHosting;

    @Column(name = "domain_risk_score")
    private double domainRiskScore;

    @Column(name = "safe_browsing_status", length = 32)
    private String safeBrowsingStatus;

    @Column(name = "safe_browsing_threat_type", length = 64)
    private String safeBrowsingThreatType;

    @Column(name = "mx_status", length = 32)
    private String mxStatus;

    @Column(name = "rdap_status", length = 32)
    private String rdapStatus;

    public DomainVerificationEntity() {
    }

    public Long getId() {
        return id;
    }

    public OpportunityScan getScan() {
        return scan;
    }

    public void setScan(OpportunityScan scan) {
        this.scan = scan;
    }

    public String getDomainName() {
        return domainName;
    }

    public void setDomainName(String domainName) {
        this.domainName = domainName;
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

    public boolean isDisposable() {
        return isDisposable;
    }

    public void setDisposable(boolean disposable) {
        isDisposable = disposable;
    }

    public boolean isLookalike() {
        return isLookalike;
    }

    public void setLookalike(boolean lookalike) {
        isLookalike = lookalike;
    }

    public String getTargetBrand() {
        return targetBrand;
    }

    public void setTargetBrand(String targetBrand) {
        this.targetBrand = targetBrand;
    }

    public boolean isFreeHosting() {
        return isFreeHosting;
    }

    public void setFreeHosting(boolean freeHosting) {
        isFreeHosting = freeHosting;
    }

    public double getDomainRiskScore() {
        return domainRiskScore;
    }

    public void setDomainRiskScore(double domainRiskScore) {
        this.domainRiskScore = domainRiskScore;
    }

    public String getSafeBrowsingStatus() {
        return safeBrowsingStatus;
    }

    public void setSafeBrowsingStatus(String safeBrowsingStatus) {
        this.safeBrowsingStatus = safeBrowsingStatus;
    }

    public String getSafeBrowsingThreatType() {
        return safeBrowsingThreatType;
    }

    public void setSafeBrowsingThreatType(String safeBrowsingThreatType) {
        this.safeBrowsingThreatType = safeBrowsingThreatType;
    }

    public String getMxStatus() {
        return mxStatus;
    }

    public void setMxStatus(String mxStatus) {
        this.mxStatus = mxStatus;
    }

    public String getRdapStatus() {
        return rdapStatus;
    }

    public void setRdapStatus(String rdapStatus) {
        this.rdapStatus = rdapStatus;
    }
}

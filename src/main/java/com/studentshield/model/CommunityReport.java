package com.studentshield.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "community_report", indexes = {
    @Index(name = "idx_report_company", columnList = "company_name"),
    @Index(name = "idx_report_category", columnList = "scam_category")
})
public class CommunityReport {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "company_name", nullable = false)
    private String companyName;

    @Column(name = "scammer_contact")
    private String scammerContact; // UPI, Phone, Telegram, Email

    @Column(name = "scam_category", nullable = false)
    private String scamCategory;

    @Column(name = "loss_amount_inr")
    private Double lossAmountInr;

    @Column(name = "upvote_count")
    private int upvoteCount = 1;

    @Column(name = "status", length = 32)
    private String status = "VERIFIED";

    @Column(name = "description", length = 4096)
    private String description;

    @Column(name = "reported_url")
    private String reportedUrl;

    @OneToMany(mappedBy = "report", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<ReportEvidence> evidenceList = new ArrayList<>();

    public CommunityReport() {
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

    public String getScammerContact() {
        return scammerContact;
    }

    public void setScammerContact(String scammerContact) {
        this.scammerContact = scammerContact;
    }

    public String getScamCategory() {
        return scamCategory;
    }

    public void setScamCategory(String scamCategory) {
        this.scamCategory = scamCategory;
    }

    public Double getLossAmountInr() {
        return lossAmountInr;
    }

    public void setLossAmountInr(Double lossAmountInr) {
        this.lossAmountInr = lossAmountInr;
    }

    public int getUpvoteCount() {
        return upvoteCount;
    }

    public void setUpvoteCount(int upvoteCount) {
        this.upvoteCount = upvoteCount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getReportedUrl() {
        return reportedUrl;
    }

    public void setReportedUrl(String reportedUrl) {
        this.reportedUrl = reportedUrl;
    }

    public List<ReportEvidence> getEvidenceList() {
        return evidenceList;
    }

    public void setEvidenceList(List<ReportEvidence> evidenceList) {
        this.evidenceList = evidenceList;
    }

    public void addEvidence(ReportEvidence evidence) {
        evidenceList.add(evidence);
        evidence.setReport(this);
    }
}

package com.studentshield.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "report_evidence")
public class ReportEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id")
    @JsonIgnore
    private CommunityReport report;

    @Column(name = "evidence_type", length = 32)
    private String evidenceType; // SCREENSHOT, UPI_TRANSACTION, OFFER_LETTER, CHAT_TRANSCRIPT

    @Column(name = "evidence_url", length = 1024)
    private String evidenceUrl;

    @Column(name = "description", length = 1024)
    private String description;

    public ReportEvidence() {
    }

    public ReportEvidence(String evidenceType, String evidenceUrl, String description) {
        this.evidenceType = evidenceType;
        this.evidenceUrl = evidenceUrl;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public CommunityReport getReport() {
        return report;
    }

    public void setReport(CommunityReport report) {
        this.report = report;
    }

    public String getEvidenceType() {
        return evidenceType;
    }

    public void setEvidenceType(String evidenceType) {
        this.evidenceType = evidenceType;
    }

    public String getEvidenceUrl() {
        return evidenceUrl;
    }

    public void setEvidenceUrl(String evidenceUrl) {
        this.evidenceUrl = evidenceUrl;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

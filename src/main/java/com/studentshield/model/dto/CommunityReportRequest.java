package com.studentshield.model.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.List;

public class CommunityReportRequest {

    @NotBlank(message = "Company name or scammer entity name is required")
    private String companyName;

    private String scammerContact; // UPI ID, phone, telegram handle, email

    @NotBlank(message = "Scam category is required")
    private String scamCategory; // ADVANCE_FEE_EXTORTION, TASK_BASED_PONZI, BRAND_IMPERSONATION, etc.

    private Double lossAmountInr;

    @NotBlank(message = "Description of the scam incident is required")
    private String description;

    private String reportedUrl;

    private List<String> evidenceUrls = new ArrayList<>();

    public CommunityReportRequest() {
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

    public List<String> getEvidenceUrls() {
        return evidenceUrls;
    }

    public void setEvidenceUrls(List<String> evidenceUrls) {
        this.evidenceUrls = evidenceUrls;
    }
}

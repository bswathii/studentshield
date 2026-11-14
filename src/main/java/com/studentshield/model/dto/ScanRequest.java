package com.studentshield.model.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ScanRequest {

    private String companyName;
    private String recruiterEmail;
    private String opportunityUrl;

    @NotBlank(message = "Raw description / text is required for assessment")
    private String rawDescription;

    private String communicationChannel; // WHATSAPP, TELEGRAM, EMAIL, SMS, OFFICIAL_PORTAL

    public ScanRequest() {
    }

    public ScanRequest(String companyName, String recruiterEmail, String opportunityUrl, String rawDescription, String communicationChannel) {
        this.companyName = companyName;
        this.recruiterEmail = recruiterEmail;
        this.opportunityUrl = opportunityUrl;
        this.rawDescription = rawDescription;
        this.communicationChannel = communicationChannel;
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

    public String getRawDescription() {
        return rawDescription;
    }

    public void setRawDescription(String rawDescription) {
        this.rawDescription = rawDescription;
    }

    public String getCommunicationChannel() {
        return communicationChannel;
    }

    public void setCommunicationChannel(String communicationChannel) {
        this.communicationChannel = communicationChannel;
    }
}

package com.studentshield.service;

import com.studentshield.model.CommunityReport;
import com.studentshield.model.ReportEvidence;
import com.studentshield.model.dto.CommunityReportRequest;
import com.studentshield.repository.CommunityReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class CommunityReportService {

    private final CommunityReportRepository reportRepository;

    public CommunityReportService(CommunityReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    @Transactional
    public CommunityReport submitReport(CommunityReportRequest request) {
        CommunityReport report = new CommunityReport();
        report.setCompanyName(request.getCompanyName().trim());
        report.setScammerContact(request.getScammerContact() != null ? request.getScammerContact().trim() : null);
        report.setScamCategory(request.getScamCategory());
        report.setLossAmountInr(request.getLossAmountInr() != null ? request.getLossAmountInr() : 0.0);
        report.setDescription(request.getDescription().trim());
        report.setReportedUrl(request.getReportedUrl() != null ? request.getReportedUrl().trim() : null);
        report.setStatus("VERIFIED");
        report.setUpvoteCount(1);

        if (request.getEvidenceUrls() != null) {
            for (String url : request.getEvidenceUrls()) {
                if (url != null && !url.isBlank()) {
                    report.addEvidence(new ReportEvidence("LINK", url.trim(), "User submitted supporting evidence"));
                }
            }
        }

        return reportRepository.save(report);
    }

    @Transactional
    public Optional<CommunityReport> upvoteReport(UUID id) {
        return reportRepository.findById(id).map(report -> {
            report.setUpvoteCount(report.getUpvoteCount() + 1);
            return reportRepository.save(report);
        });
    }

    public List<CommunityReport> getRecentReports() {
        return reportRepository.findTop50ByOrderByCreatedAtDesc();
    }

    public List<CommunityReport> searchReports(String query) {
        if (query == null || query.isBlank()) {
            return getRecentReports();
        }
        return reportRepository.findByCompanyNameContainingIgnoreCase(query.trim());
    }

    public Optional<CommunityReport> getReportById(UUID id) {
        return reportRepository.findById(id);
    }
}

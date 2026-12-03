package com.studentshield.controller;

import com.studentshield.model.CommunityReport;
import com.studentshield.model.OpportunityScan;
import com.studentshield.model.dto.CommunityReportRequest;
import com.studentshield.model.dto.ScanRequest;
import com.studentshield.model.dto.ScanResponse;
import com.studentshield.repository.OpportunityScanRepository;
import com.studentshield.service.CommunityReportService;
import com.studentshield.service.OpportunityAssessmentService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Controller
public class WebViewController {

    private final OpportunityAssessmentService assessmentService;
    private final CommunityReportService communityReportService;
    private final OpportunityScanRepository scanRepository;

    public WebViewController(
            OpportunityAssessmentService assessmentService,
            CommunityReportService communityReportService,
            OpportunityScanRepository scanRepository) {
        this.assessmentService = assessmentService;
        this.communityReportService = communityReportService;
        this.scanRepository = scanRepository;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("scanRequest", new ScanRequest());
        model.addAttribute("recentScans", scanRepository.findTop20ByOrderByCreatedAtDesc());
        return "index";
    }

    @PostMapping("/scan")
    public String handleScan(
            @ModelAttribute ScanRequest scanRequest,
            HttpServletRequest request,
            Model model) {

        String clientIp = request.getHeader("X-Forwarded-For");
        if (clientIp == null || clientIp.isBlank()) {
            clientIp = request.getRemoteAddr();
        }

        ScanResponse response = assessmentService.assessOpportunity(scanRequest, clientIp);

        // If input was insufficient, show inline error on home page instead of redirect
        if ("INSUFFICIENT_DATA".equals(response.getVerdict())) {
            model.addAttribute("scanRequest", scanRequest);
            model.addAttribute("recentScans", scanRepository.findTop20ByOrderByCreatedAtDesc());
            model.addAttribute("insufficientDataError", response.getVerdictDescription());
            return "index";
        }

        return "redirect:/result/" + response.getScanId();
    }

    @GetMapping("/result/{id}")
    public String showResult(@PathVariable UUID id, Model model) {
        OpportunityScan scan = scanRepository.findById(id).orElse(null);
        if (scan == null) {
            return "redirect:/";
        }
        model.addAttribute("scan", scan);
        return "scan-result";
    }

    @GetMapping("/community")
    public String community(Model model, @RequestParam(required = false) String q) {
        model.addAttribute("reportRequest", new CommunityReportRequest());
        model.addAttribute("reports", communityReportService.searchReports(q));
        model.addAttribute("searchQuery", q != null ? q : "");
        return "community";
    }

    @PostMapping("/community/report")
    public String handleCommunityReport(@ModelAttribute CommunityReportRequest reportRequest) {
        communityReportService.submitReport(reportRequest);
        return "redirect:/community?success=true";
    }

    @PostMapping("/community/upvote/{id}")
    public String handleUpvote(@PathVariable UUID id) {
        communityReportService.upvoteReport(id);
        return "redirect:/community";
    }

    @GetMapping("/research")
    public String research(Model model) {
        return "research";
    }
}

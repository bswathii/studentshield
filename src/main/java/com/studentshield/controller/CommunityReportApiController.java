package com.studentshield.controller;

import com.studentshield.model.CommunityReport;
import com.studentshield.model.dto.CommunityReportRequest;
import com.studentshield.service.CommunityReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/community")
@Tag(name = "Community Flagging & Evidence Ledger", description = "Crowdsourced scam intelligence, reported UPIs, and fraudulent employer records")
public class CommunityReportApiController {

    private final CommunityReportService communityReportService;

    public CommunityReportApiController(CommunityReportService communityReportService) {
        this.communityReportService = communityReportService;
    }

    @PostMapping("/report")
    @Operation(summary = "Submit Scam Incident Report", description = "Allows students to flag confirmed scam offers, UPI handles, extortion amounts, and evidence.")
    public ResponseEntity<CommunityReport> submitReport(@Valid @RequestBody CommunityReportRequest request) {
        CommunityReport report = communityReportService.submitReport(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(report);
    }

    @GetMapping("/reports")
    @Operation(summary = "Get Recent Community Scam Reports", description = "Returns latest verified crowdsourced scam entries with upvote consensus.")
    public ResponseEntity<List<CommunityReport>> getReports(@RequestParam(required = false) String q) {
        if (q != null && !q.isBlank()) {
            return ResponseEntity.ok(communityReportService.searchReports(q));
        }
        return ResponseEntity.ok(communityReportService.getRecentReports());
    }

    @PostMapping("/report/{id}/upvote")
    @Operation(summary = "Upvote Scam Report", description = "Increases community consensus score for confirmed fraud incident.")
    public ResponseEntity<CommunityReport> upvoteReport(@PathVariable UUID id) {
        return communityReportService.upvoteReport(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}

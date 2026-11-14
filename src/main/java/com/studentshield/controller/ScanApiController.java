package com.studentshield.controller;

import com.studentshield.model.dto.ScanRequest;
import com.studentshield.model.dto.ScanResponse;
import com.studentshield.service.OpportunityAssessmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/scan")
@Tag(name = "Opportunity Scan Intelligence", description = "Multi-signal fraud detection and risk assessment endpoints for student internships and job opportunities")
public class ScanApiController {

    private final OpportunityAssessmentService assessmentService;

    public ScanApiController(OpportunityAssessmentService assessmentService) {
        this.assessmentService = assessmentService;
    }

    @PostMapping
    @Operation(summary = "Assess Opportunity for Fraud & Financial Extortion Signals",
            description = "Performs multi-signal assessment combining calibrated ML text classification, 30 explainable heuristic rules, asynchronous DNS/MX domain intelligence, and Indian payment channel extraction.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Opportunity evaluated successfully",
                    content = @Content(schema = @Schema(implementation = ScanResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid request payload or missing required description")
    })
    public ResponseEntity<ScanResponse> scanOpportunity(
            @Valid @RequestBody ScanRequest request,
            HttpServletRequest servletRequest) {

        String clientIp = servletRequest.getHeader("X-Forwarded-For");
        if (clientIp == null || clientIp.isBlank()) {
            clientIp = servletRequest.getRemoteAddr();
        }

        ScanResponse response = assessmentService.assessOpportunity(request, clientIp);
        return ResponseEntity.ok(response);
    }
}

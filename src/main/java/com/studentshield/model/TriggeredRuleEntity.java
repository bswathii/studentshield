package com.studentshield.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "triggered_rule")
public class TriggeredRuleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scan_id")
    @JsonIgnore
    private OpportunityScan scan;

    @Column(name = "rule_code", length = 16, nullable = false)
    private String ruleCode;

    @Column(name = "rule_name", length = 128, nullable = false)
    private String ruleName;

    @Column(name = "severity", length = 16, nullable = false)
    private String severity; // CRITICAL, HIGH, MEDIUM, LOW

    @Column(name = "weight", nullable = false)
    private int weight;

    @Column(name = "evidence_snippet", length = 1024)
    private String evidenceSnippet;

    public TriggeredRuleEntity() {
    }

    public TriggeredRuleEntity(String ruleCode, String ruleName, String severity, int weight, String evidenceSnippet) {
        this.ruleCode = ruleCode;
        this.ruleName = ruleName;
        this.severity = severity;
        this.weight = weight;
        this.evidenceSnippet = evidenceSnippet;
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

    public String getRuleCode() {
        return ruleCode;
    }

    public void setRuleCode(String ruleCode) {
        this.ruleCode = ruleCode;
    }

    public String getRuleName() {
        return ruleName;
    }

    public void setRuleName(String ruleName) {
        this.ruleName = ruleName;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = weight;
    }

    public String getEvidenceSnippet() {
        return evidenceSnippet;
    }

    public void setEvidenceSnippet(String evidenceSnippet) {
        this.evidenceSnippet = evidenceSnippet;
    }
}

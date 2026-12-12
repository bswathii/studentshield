package com.studentshield.detection.rules;

import com.studentshield.model.dto.ScanResponse.TriggeredRuleDto;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;

@Component
public class HeuristicRuleEngine {

    public record RuleEvaluationResult(
            double ruleScore,
            boolean hasCriticalRule,
            List<TriggeredRuleDto> triggeredRules
    ) {}

    /** Signals produced by the domain-verification pipeline, mapped to the placeholder rules. */
    public record DomainSignals(boolean newDomain, boolean mxMissing, boolean registrantMismatch, boolean redirectHijack) {
        public static DomainSignals none() {
            return new DomainSignals(false, false, false, false);
        }
    }

    /**
     * Evaluates all 30 pre-compiled heuristic rules against the opportunity text, recruiter email, and URL.
     */
    public RuleEvaluationResult evaluate(String rawDescription, String recruiterEmail, String opportunityUrl) {
        return evaluate(rawDescription, recruiterEmail, opportunityUrl, DomainSignals.none());
    }

    /**
     * Full evaluation. The four domain-derived rules (R17 new domain, R18 missing MX,
     * R20 registrant mismatch, R23 redirect hijack) were previously dead code matching
     * placeholder tokens that never appear in user text; they are now driven by actual
     * domain-check results.
     */
    public RuleEvaluationResult evaluate(String rawDescription, String recruiterEmail, String opportunityUrl, DomainSignals domainSignals) {
        StringBuilder combinedText = new StringBuilder();
        if (rawDescription != null) combinedText.append(rawDescription).append(" ");
        if (recruiterEmail != null) combinedText.append(recruiterEmail).append(" ");
        if (opportunityUrl != null) combinedText.append(opportunityUrl).append(" ");

        String textToAnalyze = combinedText.toString();
        List<TriggeredRuleDto> triggeredList = new ArrayList<>();
        int totalWeight = 0;
        boolean hasCritical = false;

        for (RuleCatalog.RuleDefinition def : RuleCatalog.getRules().values()) {
            Matcher matcher = def.pattern().matcher(textToAnalyze);
            if (matcher.find()) {
                // Suppress false positives: skip fee/urgency rules inside negated or optional contexts
                if (NegationDetector.isNegated(textToAnalyze, matcher.start())) {
                    continue;
                }
                if (NegationDetector.isOptionalContext(textToAnalyze, matcher.start(), matcher.end())) {
                    continue;
                }
                String snippet = extractSnippet(textToAnalyze, matcher.start(), matcher.end());
                triggeredList.add(new TriggeredRuleDto(
                        def.code(),
                        def.name(),
                        def.severity(),
                        def.weight(),
                        snippet
                ));
                totalWeight += def.weight();
                if ("CRITICAL".equalsIgnoreCase(def.severity())) {
                    hasCritical = true;
                }
            }
        }

        // Domain-derived rules (real check results, not text patterns)
        if (domainSignals != null) {
            if (domainSignals.newDomain()) {
                RuleCatalog.RuleDefinition def = RuleCatalog.getRule("R17");
                triggeredList.add(new TriggeredRuleDto(def.code(), def.name(), def.severity(), def.weight(), "Domain registered within the last 45 days (RDAP registration record)"));
                totalWeight += def.weight();
            }
            if (domainSignals.mxMissing()) {
                RuleCatalog.RuleDefinition def = RuleCatalog.getRule("R18");
                triggeredList.add(new TriggeredRuleDto(def.code(), def.name(), def.severity(), def.weight(), "Domain publishes no DNS mail-exchange (MX) records"));
                totalWeight += def.weight();
            }
            if (domainSignals.registrantMismatch()) {
                RuleCatalog.RuleDefinition def = RuleCatalog.getRule("R20");
                triggeredList.add(new TriggeredRuleDto(def.code(), def.name(), def.severity(), def.weight(), "Domain registrant entity does not match the claimed company"));
                totalWeight += def.weight();
            }
            if (domainSignals.redirectHijack()) {
                RuleCatalog.RuleDefinition def = RuleCatalog.getRule("R23");
                triggeredList.add(new TriggeredRuleDto(def.code(), def.name(), def.severity(), def.weight(), "Domain redirects to an unrelated third-party site"));
                totalWeight += def.weight();
            }
        }

        // Normalize rule score to [0.0, 100.0]
        // An aggregate rule weight of 60+ is considered max risk (100.0)
        double normalizedScore = Math.min(100.0, (totalWeight / 60.0) * 100.0);
        normalizedScore = Math.round(normalizedScore * 10.0) / 10.0;

        return new RuleEvaluationResult(normalizedScore, hasCritical, triggeredList);
    }

    private String extractSnippet(String text, int start, int end) {
        int contextRadius = 40;
        int windowStart = Math.max(0, start - contextRadius);
        int windowEnd = Math.min(text.length(), end + contextRadius);

        String prefix = (windowStart > 0) ? "..." : "";
        String suffix = (windowEnd < text.length()) ? "..." : "";

        return prefix + text.substring(windowStart, windowEnd).trim().replaceAll("\\s+", " ") + suffix;
    }
}

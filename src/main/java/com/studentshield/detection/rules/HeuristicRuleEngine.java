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

    /**
     * Evaluates all 30 pre-compiled heuristic rules against the opportunity text, recruiter email, and URL.
     */
    public RuleEvaluationResult evaluate(String rawDescription, String recruiterEmail, String opportunityUrl) {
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

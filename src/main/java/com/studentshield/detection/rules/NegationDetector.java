package com.studentshield.detection.rules;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detects whether a regex match sits inside a negated or benign context
 * ("no registration fee", "optional certificate", "we do not charge").
 * Prevents the classic false positive where a scam rule fires on a
 * reassurance statement.
 */
public final class NegationDetector {

    private static final Pattern NEGATION_PATTERN = Pattern.compile(
            "(?i)\\b(no|not|never|without|zero|nil|no\s+need\s+to\s+pay|doesn'?t|does\s+not|don'?t|do\s+not|" +
            "isn'?t|is\s+not|won'?t|will\s+not|can'?t|cannot|free\s+of\s+charge|at\s+no\s+cost|waived)\\b"
    );

    private static final Pattern OPTIONAL_PATTERN = Pattern.compile(
            "(?i)\\b(optional|optionally|voluntary|voluntarily|no\s+obligation|choose\s+to\s+pay|if\s+you\s+wish)\\b"
    );

    private static final int WINDOW = 60;

    private NegationDetector() {}

    public static boolean isNegated(String text, int matchStart) {
        if (text == null || text.isEmpty()) return false;
        int windowStart = Math.max(0, matchStart - WINDOW);
        String before = text.substring(windowStart, matchStart).toLowerCase();

        Matcher neg = NEGATION_PATTERN.matcher(before);
        if (neg.find()) {
            // Guard: ignore negation words separated from the match by a sentence break
            String segment = before.substring(neg.end());
            if (!segment.contains(".") && !segment.contains("!") && !segment.contains("?")) {
                return true;
            }
        }
        return false;
    }

    public static boolean isOptionalContext(String text, int matchStart, int matchEnd) {
        if (text == null || text.isEmpty()) return false;
        int windowStart = Math.max(0, matchStart - WINDOW);
        int windowEnd = Math.min(text.length(), matchEnd + WINDOW);
        String around = text.substring(windowStart, windowEnd).toLowerCase();
        return OPTIONAL_PATTERN.matcher(around).find();
    }
}

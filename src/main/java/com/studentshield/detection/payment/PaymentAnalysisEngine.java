package com.studentshield.detection.payment;

import com.studentshield.detection.rules.NegationDetector;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tier 4: Payment & Financial Request Analysis Engine.
 * Extracts Indian UPI handles, phone numbers for GPay/PhonePe, Crypto wallets, and financial amounts.
 */
@Component
public class PaymentAnalysisEngine {

    public record PaymentAnalysisResult(
            double paymentScore,
            boolean financialDemandDetected,
            List<String> upiHandles,
            List<String> phoneNumbers,
            List<Double> detectedAmountsInr,
            List<String> paymentChannels
    ) {}

    private static final Pattern UPI_PATTERN = Pattern.compile(
            "\\b[a-zA-Z0-9.\\-_]{2,64}@(okaxis|okhdfcbank|oksbi|paytm|ybl|ibl|axl|kotak|barodampay|upi)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern PHONE_PAY_PATTERN = Pattern.compile(
            "(?i)(?:gpay|phonepe|paytm|whatsapp)\\s*(?:number|no\\.?)?\\s*[:\\-]?\\s*([6-9]\\d{9})\\b"
    );

    private static final Pattern CRYPTO_PATTERN = Pattern.compile(
            "\\b(T[A-Za-z1-9]{33}|0x[a-fA-F0-9]{40}|[13][a-km-zA-HJ-NP-Z1-9]{25,34})\\b"
    );

    private static final Pattern AMOUNT_PATTERN = Pattern.compile(
            "(?i)(?:rs\\.?|inr|₹)\\s*([0-9]{1,3}(?:,[0-9]{3})*|[0-9]+)"
    );

    private static final Pattern FEE_KEYWORD_PATTERN = Pattern.compile(
            "(?i)\\b(registration\\s*fee|deposit|processing\\s*charge|kit\\s*charge|training\\s*fee|security\\s*deposit|badge\\s*fee)\\b"
    );

    public PaymentAnalysisResult analyze(String text) {
        if (text == null || text.isBlank()) {
            return new PaymentAnalysisResult(0.0, false, List.of(), List.of(), List.of(), List.of());
        }

        List<String> upis = new ArrayList<>();
        List<String> phones = new ArrayList<>();
        List<Double> amounts = new ArrayList<>();
        List<String> channels = new ArrayList<>();

        Matcher upiMatcher = UPI_PATTERN.matcher(text);
        while (upiMatcher.find()) {
            upis.add(upiMatcher.group().toLowerCase());
            channels.add("UPI: " + upiMatcher.group());
        }

        Matcher phoneMatcher = PHONE_PAY_PATTERN.matcher(text);
        while (phoneMatcher.find()) {
            phones.add(phoneMatcher.group(1));
            channels.add("Mobile P2P Payment: " + phoneMatcher.group(1));
        }

        Matcher cryptoMatcher = CRYPTO_PATTERN.matcher(text);
        while (cryptoMatcher.find()) {
            channels.add("Crypto Wallet: " + cryptoMatcher.group());
        }

        Matcher amtMatcher = AMOUNT_PATTERN.matcher(text);
        while (amtMatcher.find()) {
            try {
                String cleanNum = amtMatcher.group(1).replace(",", "");
                double amt = Double.parseDouble(cleanNum);
                if (amt >= 100 && amt <= 200000) {
                    amounts.add(amt);
                }
            } catch (NumberFormatException ignored) {
            }
        }

        // Fee keywords only count when NOT inside a negated/optional context,
        // e.g. "no registration fee" or "optional certification fee" must not score.
        Matcher feeMatcher = FEE_KEYWORD_PATTERN.matcher(text);
        boolean feeKeywordFound = false;
        while (feeMatcher.find()) {
            if (!NegationDetector.isNegated(text, feeMatcher.start())
                    && !NegationDetector.isOptionalContext(text, feeMatcher.start(), feeMatcher.end())) {
                feeKeywordFound = true;
                break;
            }
        }
        // UPI/phone handles in a negated context ("never send money to any UPI id") don't count as a demand
        upis.removeIf(upi -> NegationDetector.isNegated(text, text.toLowerCase().indexOf(upi)));
        boolean financialDemand = !upis.isEmpty() || !phones.isEmpty() || feeKeywordFound;

        double score = 0.0;
        if (!upis.isEmpty()) {
            score += 55.0; // UPI is primary vector for P2P extortion
        }
        if (!phones.isEmpty()) {
            score += 30.0;
        }
        if (cryptoMatcher.reset().find()) {
            score += 45.0;
        }
        if (feeKeywordFound) {
            score += 25.0;
        }

        score = Math.min(100.0, score);
        score = Math.round(score * 10.0) / 10.0;

        return new PaymentAnalysisResult(score, financialDemand, upis, phones, amounts, channels);
    }
}

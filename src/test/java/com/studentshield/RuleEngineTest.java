package com.studentshield;

import com.studentshield.detection.rules.HeuristicRuleEngine;
import com.studentshield.detection.rules.HeuristicRuleEngine.RuleEvaluationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RuleEngineTest {

    private HeuristicRuleEngine ruleEngine;

    @BeforeEach
    void setUp() {
        ruleEngine = new HeuristicRuleEngine();
    }

    @Test
    @DisplayName("R01 & R04: Detects upfront registration fee and UPI payment handle")
    void testRegistrationFeeAndUpi() {
        String text = "Congratulations! To confirm your internship, please pay nominal registration fee of Rs 999 to UPI ID: quickpay@okaxis.";
        RuleEvaluationResult result = ruleEngine.evaluate(text, null, null);

        assertTrue(result.ruleScore() > 40.0);
        assertTrue(result.hasCriticalRule());
        assertTrue(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R01")));
        assertTrue(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R04")));
    }

    @Test
    @DisplayName("R03: Detects refundable laptop security deposit")
    void testRefundableLaptopDeposit() {
        String text = "You will receive a Dell Laptop. As per logistics insurance, pay refundable laptop deposit of Rs 4,500.";
        RuleEvaluationResult result = ruleEngine.evaluate(text, null, null);

        assertTrue(result.hasCriticalRule());
        assertTrue(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R03")));
    }

    @Test
    @DisplayName("R10: Detects public webmail impersonating MNC enterprise brand")
    void testPublicWebmailForMnc() {
        String text = "Campus Recruitment Drive 2026. Send resume to hr-tcs-careers@gmail.com";
        RuleEvaluationResult result = ruleEngine.evaluate(text, "hr-tcs-careers@gmail.com", null);

        assertTrue(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R10")));
    }

    @Test
    @DisplayName("R27: Detects bank OTP and credential solicitation")
    void testOtpSolicitation() {
        String text = "Share the 6-digit bank verification OTP with our HR executive to activate salary account.";
        RuleEvaluationResult result = ruleEngine.evaluate(text, null, null);

        assertTrue(result.hasCriticalRule());
        assertTrue(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R27")));
    }

    @Test
    @DisplayName("R28: Detects task-based YouTube like and subscribe ponzi scam")
    void testYouTubeTaskScam() {
        String text = "Earn Rs 3000 daily part-time! Like YouTube videos and send screenshot to get daily payout.";
        RuleEvaluationResult result = ruleEngine.evaluate(text, null, null);

        assertTrue(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R28")));
        assertTrue(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R05")));
    }

    @Test
    @DisplayName("Negation: 'No registration fee is required' must NOT trigger R01")
    void testNegatedRegistrationFee() {
        String text = "This is a legitimate internship. No registration fee is required, and we never charge candidates at any stage.";
        RuleEvaluationResult result = ruleEngine.evaluate(text, null, null);

        assertFalse(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R01")));
        assertFalse(result.hasCriticalRule());
    }

    @Test
    @DisplayName("Optional context: 'Optional certification fee' must NOT trigger payment rules")
    void testOptionalCertificationFee() {
        String text = "On completing the internship, an optional certificate fee of Rs 499 applies if you wish to receive a printed certificate.";
        RuleEvaluationResult result = ruleEngine.evaluate(text, null, null);

        assertFalse(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R01")));
        assertFalse(result.hasCriticalRule());
    }

    @Test
    @DisplayName("Domain signals: new-domain and missing-MX signals fire R17 and R18")
    void testDomainSignalsFireDeadRules() {
        String text = "We are hiring interns. Apply soon.";
        var signals = new HeuristicRuleEngine.DomainSignals(true, true, false, false);
        RuleEvaluationResult result = ruleEngine.evaluate(text, null, null, signals);

        assertTrue(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R17")));
        assertTrue(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R18")));
    }

    @Test
    @DisplayName("Case and whitespace variation: rules still match mixed-case text")
    void testCaseWhitespaceVariation() {
        String text = "PAY  Registration  FEE of Rs 500 to confirm your seat.";
        RuleEvaluationResult result = ruleEngine.evaluate(text, null, null);

        assertTrue(result.triggeredRules().stream().anyMatch(r -> r.getCode().equals("R01")));
    }

    @Test
    @DisplayName("Clean Opportunity: Genuine job description triggers zero predatory rules")
    void testCleanGenuineJob() {
        String text = "We are hiring a Full-Stack Engineering Intern in Bengaluru. Selection process includes an online coding assessment and technical interview.";
        RuleEvaluationResult result = ruleEngine.evaluate(text, "campus@infosys.com", "https://infosys.com/careers");

        assertEquals(0.0, result.ruleScore());
        assertFalse(result.hasCriticalRule());
        assertTrue(result.triggeredRules().isEmpty());
    }
}

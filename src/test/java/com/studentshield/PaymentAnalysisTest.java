package com.studentshield;

import com.studentshield.detection.payment.PaymentAnalysisEngine;
import com.studentshield.detection.payment.PaymentAnalysisEngine.PaymentAnalysisResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentAnalysisTest {

    private PaymentAnalysisEngine paymentEngine;

    @BeforeEach
    void setUp() {
        paymentEngine = new PaymentAnalysisEngine();
    }

    @Test
    @DisplayName("UPI Extraction: Extracts UPI handles and flags financial demand")
    void testUpiExtraction() {
        String text = "Please pay registration fee of Rs 1,499 to UPI: studentfee.desk@paytm or quickpay@okaxis immediately.";
        PaymentAnalysisResult result = paymentEngine.analyze(text);

        assertTrue(result.financialDemandDetected());
        assertTrue(result.paymentScore() >= 50.0);
        assertEquals(2, result.upiHandles().size());
        assertTrue(result.upiHandles().contains("studentfee.desk@paytm"));
        assertTrue(result.upiHandles().contains("quickpay@okaxis"));
        assertTrue(result.detectedAmountsInr().contains(1499.0));
    }

    @Test
    @DisplayName("Negation: 'No registration fee' and 'never charge' yield zero payment risk")
    void testNegatedFeeIsNotDemand() {
        String text = "Good news — no registration fee is required and we never charge candidates. UPI is only used to pay YOUR stipend.";
        PaymentAnalysisResult result = paymentEngine.analyze(text);

        assertFalse(result.financialDemandDetected());
        assertEquals(0.0, result.paymentScore());
    }

    @Test
    @DisplayName("Clean Opportunity: Zero payment requests yield 0 payment risk score")
    void testCleanPayment() {
        String text = "This is a 6-month paid internship with stipend of INR 25,000 per month. No fees are ever charged.";
        PaymentAnalysisResult result = paymentEngine.analyze(text);

        assertFalse(result.financialDemandDetected());
        assertEquals(0.0, result.paymentScore());
        assertTrue(result.upiHandles().isEmpty());
    }
}

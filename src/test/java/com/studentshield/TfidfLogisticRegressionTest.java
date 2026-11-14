package com.studentshield;

import com.studentshield.detection.ml.TfidfLogisticRegressionClassifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.DefaultResourceLoader;

import static org.junit.jupiter.api.Assertions.*;

class TfidfLogisticRegressionTest {

    private TfidfLogisticRegressionClassifier classifier;

    @BeforeEach
    void setUp() {
        classifier = new TfidfLogisticRegressionClassifier(new DefaultResourceLoader());
        classifier.init();
    }

    @Test
    @DisplayName("ML Runtime: Model weights loaded successfully and metadata populated")
    void testModelLoaded() {
        var metadata = classifier.getModelMetadata();
        assertNotNull(metadata);
        assertTrue(metadata.containsKey("vocabularySize"));
        int vocabSize = (int) metadata.get("vocabularySize");
        assertTrue(vocabSize > 100);
    }

    @Test
    @DisplayName("ML Prediction: High scam score for upfront registration fee text")
    void testScamPrediction() {
        String scamText = "Congratulations! Selected for Web Development Internship. Pay Rs 1,499 registration fee to UPI studentfee.desk@paytm. Offer expires in 2 hours!";
        double score = classifier.predictScamProbability(scamText);
        assertTrue(score >= 70.0, "Expected high scam score, got: " + score);
    }

    @Test
    @DisplayName("ML Prediction: Low scam score for genuine engineering internship")
    void testGenuinePrediction() {
        String genuineText = "Looking for a Software Development Intern in Bengaluru to design RESTful microservices and write unit tests. Technical assessment and team round.";
        double score = classifier.predictScamProbability(genuineText);
        assertTrue(score <= 40.0, "Expected low scam score, got: " + score);
    }
}

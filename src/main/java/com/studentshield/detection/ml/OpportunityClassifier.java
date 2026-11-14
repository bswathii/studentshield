package com.studentshield.detection.ml;

import java.util.Map;

/**
 * Decoupled ML Opportunity Classifier interface for pure Java runtime inference.
 */
public interface OpportunityClassifier {

    /**
     * Calculates the statistical text classification scam probability in [0.0, 100.0].
     *
     * @param text raw opportunity text (title, JD, description)
     * @return scam probability score between 0.0 and 100.0
     */
    double predictScamProbability(String text);

    /**
     * Returns model metadata, vocabulary size, and training metrics.
     */
    Map<String, Object> getModelMetadata();
}

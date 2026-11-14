package com.studentshield.detection.ml;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure Java TF-IDF Vectorizer and Calibrated Logistic Regression Runtime.
 * Completely immune to ARM64 native linear algebra issues and C-extension blocks.
 */
@Component
public class TfidfLogisticRegressionClassifier implements OpportunityClassifier {

    private static final Logger log = LoggerFactory.getLogger(TfidfLogisticRegressionClassifier.class);

    private final ResourceLoader resourceLoader;
    private final Map<String, Integer> vocabulary = new HashMap<>();
    private final List<Double> idfWeights = new ArrayList<>();
    private final List<Double> featureWeights = new ArrayList<>();
    private double intercept = 0.0;
    private double decisionThreshold = 0.5;
    private final Map<String, Object> metadata = new HashMap<>();

    private static final Set<String> STOPWORDS = Set.of(
            "a", "about", "above", "after", "again", "against", "all", "am", "an", "and", "any", "are", "aren't",
            "as", "at", "be", "because", "been", "before", "being", "below", "between", "both", "but", "by", "can",
            "can't", "cannot", "could", "did", "do", "does", "doing", "don't", "down", "during", "each", "few",
            "for", "from", "further", "had", "has", "have", "having", "he", "her", "here", "hers", "herself",
            "him", "himself", "his", "how", "i", "if", "in", "into", "is", "isn't", "it", "its", "itself", "let's",
            "me", "more", "most", "my", "myself", "no", "nor", "not", "of", "off", "on", "once", "only", "or",
            "other", "ought", "our", "ours", "ourselves", "out", "over", "own", "same", "she", "should", "so",
            "some", "such", "than", "that", "the", "their", "theirs", "them", "themselves", "then", "there",
            "these", "they", "this", "those", "through", "to", "too", "under", "until", "up", "very", "was",
            "we", "were", "what", "when", "where", "which", "while", "who", "whom", "why", "with", "would",
            "you", "your", "yours", "yourself", "yourselves"
    );

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[\\w\\.-]+@[\\w\\.-]+");
    private static final Pattern URL_PATTERN = Pattern.compile("https?://\\S+");
    private static final Pattern MONEY_PATTERN = Pattern.compile("(?i)(rs\\.?|inr|₹)\\s*\\d+[\\d,]*");
    private static final Pattern PHONE_PATTERN = Pattern.compile("\\b\\d{10}\\b");
    private static final Pattern WORD_PATTERN = Pattern.compile("[a-z_]{2,}");

    public TfidfLogisticRegressionClassifier(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    @PostConstruct
    public void init() {
        try {
            Resource resource = resourceLoader.getResource("classpath:model/model_weights.json");
            if (!resource.exists()) {
                log.warn("model_weights.json not found on classpath. ML classifier running in mock fallback mode.");
                return;
            }

            ObjectMapper mapper = new ObjectMapper();
            try (InputStream is = resource.getInputStream()) {
                JsonNode root = mapper.readTree(is);
                String modelName = root.path("modelName").asText("StudentShield-TFIDF-v1");
                this.intercept = root.path("intercept").asDouble(0.0);
                this.decisionThreshold = root.path("decisionThreshold").asDouble(0.5);

                JsonNode vocabNode = root.path("vocabulary");
                Iterator<Map.Entry<String, JsonNode>> fields = vocabNode.fields();
                while (fields.hasNext()) {
                    Map.Entry<String, JsonNode> entry = fields.next();
                    this.vocabulary.put(entry.getKey(), entry.getValue().asInt());
                }

                JsonNode idfNode = root.path("idf");
                for (JsonNode val : idfNode) {
                    this.idfWeights.add(val.asDouble());
                }

                JsonNode weightsNode = root.path("weights");
                for (JsonNode val : weightsNode) {
                    this.featureWeights.add(val.asDouble());
                }

                metadata.put("modelName", modelName);
                metadata.put("vocabularySize", this.vocabulary.size());
                metadata.put("intercept", this.intercept);
                metadata.put("decisionThreshold", this.decisionThreshold);

                log.info("Loaded StudentShield ML Model '{}' with {} vocabulary terms.", modelName, this.vocabulary.size());
            }
        } catch (Exception e) {
            log.error("Failed to load ML model weights: {}", e.getMessage(), e);
        }
    }

    @Override
    public double predictScamProbability(String text) {
        if (text == null || text.isBlank() || vocabulary.isEmpty()) {
            return 10.0; // Baseline low risk for empty
        }

        List<String> tokens = tokenize(text);
        Map<Integer, Double> tfMap = new HashMap<>();

        for (String token : tokens) {
            Integer idx = vocabulary.get(token);
            if (idx != null) {
                tfMap.put(idx, tfMap.getOrDefault(idx, 0.0) + 1.0);
            }
        }

        if (tfMap.isEmpty()) {
            return 20.0; // Neutral baseline when no vocabulary words match
        }

        // Apply sublinear tf and IDF scaling, and calculate L2 norm
        double sumSq = 0.0;
        Map<Integer, Double> tfidfVector = new HashMap<>();
        for (Map.Entry<Integer, Double> entry : tfMap.entrySet()) {
            int idx = entry.getKey();
            double count = entry.getValue();
            double idf = (idx < idfWeights.size()) ? idfWeights.get(idx) : 1.0;
            double val = (1.0 + Math.log(count)) * idf;
            tfidfVector.put(idx, val);
            sumSq += val * val;
        }

        double norm = (sumSq > 0.0) ? Math.sqrt(sumSq) : 1.0;

        // Compute dot product with logistic weights
        double z = this.intercept;
        for (Map.Entry<Integer, Double> entry : tfidfVector.entrySet()) {
            int idx = entry.getKey();
            double normalizedTfidf = entry.getValue() / norm;
            double weight = (idx < featureWeights.size()) ? featureWeights.get(idx) : 0.0;
            z += normalizedTfidf * weight;
        }

        // Sigmoid activation with clipping
        z = Math.max(-20.0, Math.min(20.0, z));
        double probability = 1.0 / (1.0 + Math.exp(-z));

        return Math.round(probability * 1000.0) / 10.0; // Scaled to [0.0, 100.0] with 1 decimal
    }

    @Override
    public Map<String, Object> getModelMetadata() {
        return Collections.unmodifiableMap(metadata);
    }

    private List<String> tokenize(String rawText) {
        String text = rawText.toLowerCase();
        text = EMAIL_PATTERN.matcher(text).replaceAll(" __email__ ");
        text = URL_PATTERN.matcher(text).replaceAll(" __url__ ");
        text = MONEY_PATTERN.matcher(text).replaceAll(" __money__ ");
        text = PHONE_PATTERN.matcher(text).replaceAll(" __phone__ ");

        List<String> words = new ArrayList<>();
        Matcher matcher = WORD_PATTERN.matcher(text);
        while (matcher.find()) {
            String w = matcher.group();
            if (!STOPWORDS.contains(w)) {
                words.add(w);
            }
        }

        List<String> tokens = new ArrayList<>(words);
        // Add bigrams
        for (int i = 0; i < words.size() - 1; i++) {
            tokens.add(words.get(i) + "_" + words.get(i + 1));
        }

        return tokens;
    }
}

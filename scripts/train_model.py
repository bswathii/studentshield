#!/usr/bin/env python3
"""
StudentShield ML Training Pipeline (Pure Python & Scikit-Learn Compatible)
Trains a calibrated TF-IDF + Logistic Regression Opportunity Classifier on the 2,000 Indian Opportunity Dataset.
Computes Precision, Recall, F1-Score, PR-AUC, and exports serialized weights for zero-dependency Java runtime.
"""

import csv
import json
import math
import os
import random
import re
from collections import Counter, defaultdict

random.seed(42)

BASE_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PROCESSED_DIR = os.path.join(BASE_DIR, "dataset", "processed")
RESOURCES_DIR = os.path.join(BASE_DIR, "src", "main", "resources", "model")
os.makedirs(RESOURCES_DIR, exist_ok=True)

STOPWORDS = {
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
}

def tokenize(text):
    text = text.lower()
    # Replace UPIs, urls, and numbers with placeholder indicators
    text = re.sub(r'[\w\.-]+@[\w\.-]+', ' __email__ ', text)
    text = re.sub(r'https?://[^\s]+', ' __url__ ', text)
    text = re.sub(r'rs\.?\s*\d+[\d,]*|inr\s*\d+[\d,]*|₹\s*\d+[\d,]*', ' __money__ ', text)
    text = re.sub(r'\b\d{10}\b', ' __phone__ ', text)
    # Tokenize words
    words = re.findall(r'[a-z_]{2,}', text)
    tokens = [w for w in words if w not in STOPWORDS]

    # Generate unigrams and bigrams
    bigrams = [f"{tokens[i]}_{tokens[i+1]}" for i in range(len(tokens) - 1)]
    return tokens + bigrams

class PureTfidfVectorizer:
    def __init__(self, max_features=1000, min_df=3):
        self.max_features = max_features
        self.min_df = min_df
        self.vocab = {}
        self.idf = []
        self.doc_count = 0

    def fit_transform(self, documents):
        self.doc_count = len(documents)
        df_counter = Counter()
        doc_tokens_list = []

        for doc in documents:
            tokens = tokenize(doc)
            unique_tokens = set(tokens)
            df_counter.update(unique_tokens)
            doc_tokens_list.append(tokens)

        # Filter by min_df and select top max_features
        filtered = [(term, count) for term, count in df_counter.items() if count >= self.min_df]
        filtered.sort(key=lambda x: x[1], reverse=True)
        selected_terms = [t for t, _ in filtered[:self.max_features]]

        self.vocab = {term: idx for idx, term in enumerate(selected_terms)}
        
        # Calculate smooth IDF: ln((1 + N) / (1 + df)) + 1
        self.idf = [0.0] * len(self.vocab)
        for term, idx in self.vocab.items():
            df = df_counter[term]
            self.idf[idx] = math.log((1.0 + self.doc_count) / (1.0 + df)) + 1.0

        return [self._transform_tokens(tokens) for tokens in doc_tokens_list]

    def transform(self, documents):
        result = []
        for doc in documents:
            tokens = tokenize(doc)
            result.append(self._transform_tokens(tokens))
        return result

    def _transform_tokens(self, tokens):
        tf = Counter(tokens)
        vector = {}
        sum_sq = 0.0

        for term, count in tf.items():
            if term in self.vocab:
                idx = self.vocab[term]
                # Sublinear TF scaling: 1 + ln(count)
                val = (1.0 + math.log(count)) * self.idf[idx]
                vector[idx] = val
                sum_sq += val * val

        # L2 normalization
        norm = math.sqrt(sum_sq) if sum_sq > 0.0 else 1.0
        return {idx: val / norm for idx, val in vector.items()}

class PureLogisticRegression:
    def __init__(self, lr=0.1, reg_lambda=0.001, epochs=150, batch_size=32):
        self.lr = lr
        self.reg_lambda = reg_lambda
        self.epochs = epochs
        self.batch_size = batch_size
        self.weights = []
        self.intercept = 0.0

    def fit(self, X, y, vocab_size):
        self.weights = [0.0] * vocab_size
        self.intercept = 0.0
        n_samples = len(y)

        indices = list(range(n_samples))

        for epoch in range(self.epochs):
            random.shuffle(indices)
            lr_t = self.lr / (1.0 + 0.01 * epoch)

            for i in range(0, n_samples, self.batch_size):
                batch_indices = indices[i:i + self.batch_size]
                grad_w = defaultdict(float)
                grad_b = 0.0
                b_size = len(batch_indices)

                for idx in batch_indices:
                    x = X[idx]
                    target = y[idx]
                    
                    # Compute dot product
                    z = self.intercept + sum(val * self.weights[k] for k, val in x.items())
                    z_clipped = max(min(z, 20.0), -20.0)
                    prob = 1.0 / (1.0 + math.exp(-z_clipped))
                    diff = prob - target

                    grad_b += diff
                    for k, val in x.items():
                        grad_w[k] += diff * val

                # Update weights
                self.intercept -= lr_t * (grad_b / b_size)
                for k, g in grad_w.items():
                    # L2 regularization update
                    reg = self.reg_lambda * self.weights[k]
                    self.weights[k] -= lr_t * (g / b_size + reg)

    def predict_proba(self, X):
        probs = []
        for x in X:
            z = self.intercept + sum(val * self.weights[k] for k, val in x.items())
            z_clipped = max(min(z, 20.0), -20.0)
            prob = 1.0 / (1.0 + math.exp(-z_clipped))
            probs.append(prob)
        return probs

    def predict(self, X, threshold=0.5):
        probs = self.predict_proba(X)
        return [1 if p >= threshold else 0 for p in probs]

def calculate_metrics(y_true, y_pred, y_probs):
    tp = sum(1 for yt, yp in zip(y_true, y_pred) if yt == 1 and yp == 1)
    fp = sum(1 for yt, yp in zip(y_true, y_pred) if yt == 0 and yp == 1)
    tn = sum(1 for yt, yp in zip(y_true, y_pred) if yt == 0 and yp == 0)
    fn = sum(1 for yt, yp in zip(y_true, y_pred) if yt == 1 and yp == 0)

    precision = tp / (tp + fp) if (tp + fp) > 0 else 0.0
    recall = tp / (tp + fn) if (tp + fn) > 0 else 0.0
    f1 = 2 * (precision * recall) / (precision + recall) if (precision + recall) > 0 else 0.0
    accuracy = (tp + tn) / len(y_true) if len(y_true) > 0 else 0.0

    # PR-AUC Calculation (Trapezoidal numerical integration over threshold sweep)
    pairs = sorted(zip(y_probs, y_true), key=lambda x: x[0], reverse=True)
    pr_points = [(0.0, 1.0)]  # (recall, precision)
    accum_tp = 0
    accum_fp = 0
    total_positives = sum(y_true)

    for prob, yt in pairs:
        if yt == 1:
            accum_tp += 1
        else:
            accum_fp += 1
        rec = accum_tp / total_positives if total_positives > 0 else 0.0
        prec = accum_tp / (accum_tp + accum_fp)
        pr_points.append((rec, prec))

    # Trapezoidal integration for PR-AUC
    pr_auc = 0.0
    for i in range(1, len(pr_points)):
        r0, p0 = pr_points[i - 1]
        r1, p1 = pr_points[i]
        pr_auc += (r1 - r0) * ((p0 + p1) / 2.0)

    return {
        "accuracy": round(accuracy, 4),
        "precision": round(precision, 4),
        "recall": round(recall, 4),
        "f1": round(f1, 4),
        "pr_auc": round(pr_auc, 4),
        "tp": tp, "fp": fp, "tn": tn, "fn": fn
    }

def main():
    print("--- Training StudentShield ML Engine (TF-IDF + Calibrated Logistic Regression) ---")
    train_path = os.path.join(PROCESSED_DIR, "train_1600.csv")
    test_path = os.path.join(PROCESSED_DIR, "test_holdout_400.csv")

    train_docs, train_y = [], []
    with open(train_path, "r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            train_docs.append(row["raw_description"])
            train_y.append(int(row["label"]))

    test_docs, test_y = [], []
    with open(test_path, "r", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            test_docs.append(row["raw_description"])
            test_y.append(int(row["label"]))

    print(f"Loaded {len(train_docs)} training samples and {len(test_docs)} holdout test samples.")

    vectorizer = PureTfidfVectorizer(max_features=800, min_df=2)
    X_train = vectorizer.fit_transform(train_docs)
    X_test = vectorizer.transform(test_docs)

    print(f"Vocabulary fitted with {len(vectorizer.vocab)} distinct tokens/bigrams.")

    classifier = PureLogisticRegression(lr=0.5, reg_lambda=0.0005, epochs=120, batch_size=32)
    classifier.fit(X_train, train_y, len(vectorizer.vocab))

    # Train Evaluation
    train_probs = classifier.predict_proba(X_train)
    train_preds = [1 if p >= 0.5 else 0 for p in train_probs]
    train_metrics = calculate_metrics(train_y, train_preds, train_probs)

    # Test Evaluation
    test_probs = classifier.predict_proba(X_test)
    test_preds = [1 if p >= 0.5 else 0 for p in test_probs]
    test_metrics = calculate_metrics(test_y, test_preds, test_probs)

    print("\n[TRAINING SET METRICS]:", json.dumps(train_metrics, indent=2))
    print("[HOLDOUT TEST SET METRICS]:", json.dumps(test_metrics, indent=2))

    # Top Positive (Scam) and Negative (Genuine) Terms
    indexed_weights = [(term, classifier.weights[idx]) for term, idx in vectorizer.vocab.items()]
    indexed_weights.sort(key=lambda x: x[1], reverse=True)
    top_scam_terms = indexed_weights[:15]
    top_genuine_terms = indexed_weights[-15:]

    print("\nTop Indicative Scam Terms:", [(t, round(w, 3)) for t, w in top_scam_terms])
    print("Top Indicative Genuine Terms:", [(t, round(w, 3)) for t, w in reversed(top_genuine_terms)])

    # Export Model Weights JSON for Spring Boot Java Pure Runtime
    model_payload = {
        "modelName": "StudentShield-TFIDF-LogReg-v1",
        "vocabularySize": len(vectorizer.vocab),
        "vocabulary": vectorizer.vocab,
        "idf": vectorizer.idf,
        "weights": classifier.weights,
        "intercept": classifier.intercept,
        "decisionThreshold": 0.5,
        "trainMetrics": train_metrics,
        "testMetrics": test_metrics,
        "topScamTerms": [t for t, _ in top_scam_terms],
        "topGenuineTerms": [t for t, _ in reversed(top_genuine_terms)]
    }

    # Save to both resources and processed
    out_paths = [
        os.path.join(RESOURCES_DIR, "model_weights.json"),
        os.path.join(PROCESSED_DIR, "model_weights.json")
    ]
    for p in out_paths:
        with open(p, "w", encoding="utf-8") as f:
            json.dump(model_payload, f, indent=2)

    print(f"\nModel exported successfully to {out_paths[0]}!")

if __name__ == "__main__":
    main()

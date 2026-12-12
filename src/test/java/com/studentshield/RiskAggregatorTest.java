package com.studentshield;

import com.studentshield.detection.ml.OpportunityClassifier;
import com.studentshield.detection.payment.PaymentAnalysisEngine;
import com.studentshield.detection.rules.HeuristicRuleEngine;
import com.studentshield.model.OpportunityScan;
import com.studentshield.model.dto.ScanRequest;
import com.studentshield.model.dto.ScanResponse;
import com.studentshield.repository.OpportunityScanRepository;
import com.studentshield.service.OpportunityAssessmentService;
import com.studentshield.verification.domain.DomainIntelligenceService;
import com.studentshield.verification.domain.DnsLookupService;
import com.studentshield.verification.domain.RdapService;
import com.studentshield.verification.webrisk.SafeBrowsingService;
import com.studentshield.verification.reputation.CorporateDomainRegistry;
import com.studentshield.verification.reputation.DisposableEmailDetector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;

import java.util.*;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class RiskAggregatorTest {

    private OpportunityAssessmentService assessmentService;
    private OpportunityScanRepository scanRepository;

    static class StubScanRepository implements OpportunityScanRepository {
        @Override
        public <S extends OpportunityScan> S save(S entity) {
            return entity;
        }

        @Override public Optional<OpportunityScan> findByRawTextHash(String rawTextHash) { return Optional.empty(); }
        @Override public List<OpportunityScan> findTop20ByOrderByCreatedAtDesc() { return List.of(); }
        @Override public List<OpportunityScan> findAll() { return List.of(); }
        @Override public List<OpportunityScan> findAll(Sort sort) { return List.of(); }
        @Override public Page<OpportunityScan> findAll(Pageable pageable) { return Page.empty(); }
        @Override public List<OpportunityScan> findAllById(Iterable<UUID> uuids) { return List.of(); }
        @Override public long count() { return 0; }
        @Override public void deleteById(UUID uuid) {}
        @Override public void delete(OpportunityScan entity) {}
        @Override public void deleteAllById(Iterable<? extends UUID> uuids) {}
        @Override public void deleteAll(Iterable<? extends OpportunityScan> entities) {}
        @Override public void deleteAll() {}
        @Override public <S extends OpportunityScan> List<S> saveAll(Iterable<S> entities) { return List.of(); }
        @Override public Optional<OpportunityScan> findById(UUID uuid) { return Optional.empty(); }
        @Override public boolean existsById(UUID uuid) { return false; }
        @Override public void flush() {}
        @Override public <S extends OpportunityScan> S saveAndFlush(S entity) { return entity; }
        @Override public <S extends OpportunityScan> List<S> saveAllAndFlush(Iterable<S> entities) { return List.of(); }
        @Override public void deleteAllInBatch(Iterable<OpportunityScan> entities) {}
        @Override public void deleteAllByIdInBatch(Iterable<UUID> uuids) {}
        @Override public void deleteAllInBatch() {}
        @Override public OpportunityScan getOne(UUID uuid) { return null; }
        @Override public OpportunityScan getById(UUID uuid) { return null; }
        @Override public OpportunityScan getReferenceById(UUID uuid) { return null; }
        @Override public <S extends OpportunityScan> Optional<S> findOne(Example<S> example) { return Optional.empty(); }
        @Override public <S extends OpportunityScan> List<S> findAll(Example<S> example) { return List.of(); }
        @Override public <S extends OpportunityScan> List<S> findAll(Example<S> example, Sort sort) { return List.of(); }
        @Override public <S extends OpportunityScan> Page<S> findAll(Example<S> example, Pageable pageable) { return Page.empty(); }
        @Override public <S extends OpportunityScan> long count(Example<S> example) { return 0; }
        @Override public <S extends OpportunityScan> boolean exists(Example<S> example) { return false; }
        @Override public <S extends OpportunityScan, R> R findBy(Example<S> example, Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) { return null; }
    }

    @BeforeEach
    void setUp() {
        OpportunityClassifier mlClassifier = new OpportunityClassifier() {
            @Override
            public double predictScamProbability(String text) {
                return 80.0;
            }
            @Override
            public Map<String, Object> getModelMetadata() {
                return Map.of("model", "stub");
            }
        };

        HeuristicRuleEngine ruleEngine = new HeuristicRuleEngine();
        CorporateDomainRegistry corporateRegistry = new CorporateDomainRegistry();
        DisposableEmailDetector emailDetector = new DisposableEmailDetector();
        DomainIntelligenceService domainService = new DomainIntelligenceService(corporateRegistry, emailDetector,
                new RdapService(), new DnsLookupService(), new SafeBrowsingService("", false));
        PaymentAnalysisEngine paymentEngine = new PaymentAnalysisEngine();

        scanRepository = new StubScanRepository();

        assessmentService = new OpportunityAssessmentService(
                mlClassifier, ruleEngine, domainService, paymentEngine, scanRepository
        );
    }

    @Test
    @DisplayName("Deterministic Override: Critical registration fee triggers score >= 75.0 and LIKELY_SCAM")
    void testCriticalFeeOverride() {
        ScanRequest request = new ScanRequest(
                "TechCorp",
                "hr@gmail.com",
                "http://freehost2.in",
                "Congratulations! You are selected. Pay refundable training kit fee of Rs 1,999 to UPI: student.fee@okaxis.",
                "WHATSAPP"
        );

        ScanResponse response = assessmentService.assessOpportunity(request, "127.0.0.1");

        assertTrue(response.getCompositeRiskScore() >= 75.0);
        assertEquals("LIKELY_SCAM", response.getVerdict());
        assertFalse(response.getTriggeredRules().isEmpty());
    }

    @Test
    @DisplayName("Credibility Dampener: Authentic corporate opportunity receives 0.6x dampener and SAFE verdict")
    void testCredibilityDampener() {
        OpportunityClassifier lowMl = new OpportunityClassifier() {
            @Override
            public double predictScamProbability(String text) {
                return 5.0;
            }
            @Override
            public Map<String, Object> getModelMetadata() {
                return Map.of("model", "low");
            }
        };

        OpportunityAssessmentService dampenerService = new OpportunityAssessmentService(
                lowMl,
                new HeuristicRuleEngine(),
                new DomainIntelligenceService(new CorporateDomainRegistry(), new DisposableEmailDetector(),
                        new RdapService(), new DnsLookupService(), new SafeBrowsingService("", false)),
                new PaymentAnalysisEngine(),
                scanRepository
        );

        ScanRequest request = new ScanRequest(
                "Infosys Limited",
                "campus.recruitment@infosys.com",
                "https://infosys.com/careers/jobs/102",
                "Software Engineering Intern Summer Cohort. Technical assessment on HackerRank followed by engineering interview. No fees or deposits are ever charged.",
                "OFFICIAL_PORTAL"
        );

        ScanResponse response = dampenerService.assessOpportunity(request, "127.0.0.1");

        assertTrue(response.getCompositeRiskScore() < 30.0);
        assertEquals("SAFE", response.getVerdict());
    }
}

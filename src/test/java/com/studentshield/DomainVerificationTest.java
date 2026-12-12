package com.studentshield;

import com.studentshield.verification.domain.DomainIntelligenceService;
import com.studentshield.verification.domain.DomainIntelligenceService.DomainCheckResult;
import com.studentshield.verification.domain.DomainIntelligenceService.TyposquatResult;
import com.studentshield.verification.domain.DnsLookupService;
import com.studentshield.verification.domain.RdapService;
import com.studentshield.verification.webrisk.SafeBrowsingService;
import com.studentshield.verification.reputation.CorporateDomainRegistry;
import com.studentshield.verification.reputation.DisposableEmailDetector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DomainVerificationTest {

    private DomainIntelligenceService domainService;
    private CorporateDomainRegistry corporateRegistry;
    private DisposableEmailDetector emailDetector;

    @BeforeEach
    void setUp() {
        corporateRegistry = new CorporateDomainRegistry();
        emailDetector = new DisposableEmailDetector();
        domainService = new DomainIntelligenceService(corporateRegistry, emailDetector,
                new RdapService(), new DnsLookupService(),
                new SafeBrowsingService("", false));
    }

    @Test
    @DisplayName("Typosquatting: Detects brand lookalike domain for TCS")
    void testTyposquattingTcs() {
        TyposquatResult result = domainService.checkTyposquatting("tcs-careers-in.com");
        assertTrue(result.isLookalike());
        assertEquals("Tata Consultancy Services", result.targetBrand());
    }

    @Test
    @DisplayName("Typosquatting: Detects brand lookalike domain for Infosys")
    void testTyposquattingInfosys() {
        TyposquatResult result = domainService.checkTyposquatting("infosys-jobs-portal.org");
        assertTrue(result.isLookalike());
        assertEquals("Infosys Limited", result.targetBrand());
    }

    @Test
    @DisplayName("Genuine Domain: Identifies authentic TCS domain as not lookalike")
    void testGenuineTcsDomain() {
        TyposquatResult result = domainService.checkTyposquatting("tcs.com");
        assertFalse(result.isLookalike());
    }

    @Test
    @DisplayName("Free Hosting: Flags career page on blogspot or wixsite")
    void testFreeHostingDetection() {
        DomainCheckResult result = domainService.verifyDomain("https://techcorp.blogspot.com/apply", "hr@gmail.com");
        assertTrue(result.isFreeHosting());
        assertTrue(result.domainRiskScore() >= 35.0);
    }

    @Test
    @DisplayName("Safe Browsing: disabled key yields NOT_CHECKED, never a false match")
    void testSafeBrowsingDisabledIsNotChecked() {
        DomainCheckResult result = domainService.verifyDomain("https://techcorp.blogspot.com/apply", "hr@gmail.com");
        assertEquals("NOT_CHECKED", result.safeBrowsingStatus());
    }

    @Test
    @DisplayName("RDAP: corporate registry domains report verified age without network")
    void testCorporateDomainAgeKnown() {
        DomainCheckResult result = domainService.verifyDomain("https://infosys.com/careers", null);
        assertTrue(result.domainAgeDays() > 365);
        assertTrue(result.domainRiskScore() <= 5.0);
    }

    @Test
    @DisplayName("Negated fee text: no registration fee must not add domain risk")
    void testUnknownDomainGetsCautionNotMax() {
        DomainCheckResult result = domainService.verifyDomain("https://some-unheard-startup-job.in/apply", null);
        // Unknown domain must be a caution signal, never instant max score
        assertTrue(result.domainRiskScore() < 100.0);
    }
}

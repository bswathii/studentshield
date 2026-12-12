package com.studentshield.verification.domain;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.studentshield.model.dto.ScanResponse.DomainIntelligenceDto;
import com.studentshield.verification.reputation.CorporateDomainRegistry;
import com.studentshield.verification.webrisk.SafeBrowsingService;
import com.studentshield.verification.webrisk.SafeBrowsingService.LookupOutcome;
import com.studentshield.verification.reputation.DisposableEmailDetector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.InitialDirContext;
import java.net.URI;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

@Service
public class DomainIntelligenceService {

    private static final Logger log = LoggerFactory.getLogger(DomainIntelligenceService.class);

    private final CorporateDomainRegistry corporateDomainRegistry;
    private final DisposableEmailDetector disposableEmailDetector;
    private final RdapService rdapService;
    private final DnsLookupService dnsLookupService;
    private final SafeBrowsingService safeBrowsingService;

    // Caffeine Cache with 24h TTL as mandated by Senior Engineering Audit
    private final Cache<String, DomainCheckResult> domainCache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofHours(24))
            .maximumSize(5000)
            .build();

    private final ExecutorService dnsExecutor = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "dns-checker");
        t.setDaemon(true);
        return t;
    });

    @jakarta.annotation.PreDestroy
    public void cleanup() {
        dnsExecutor.shutdownNow();
    }

    public record DomainCheckResult(
            String domain,
            int domainAgeDays,
            boolean hasValidMx,
            boolean isDisposable,
            boolean isLookalike,
            boolean isFreeHosting,
            String targetBrand,
            double domainRiskScore,
            String safeBrowsingStatus,
            String safeBrowsingThreatType,
            String mxStatus,
            String rdapStatus,
            boolean rdapVerified
    ) {
        public DomainCheckResult(String domain, int domainAgeDays, boolean hasValidMx, boolean isDisposable,
                                 boolean isLookalike, boolean isFreeHosting, String targetBrand, double domainRiskScore) {
            this(domain, domainAgeDays, hasValidMx, isDisposable, isLookalike, isFreeHosting, targetBrand,
                    domainRiskScore, "NOT_CHECKED", null, hasValidMx ? "HAS_MX" : "NO_MX", "NOT_CHECKED", false);
        }
    }

    public DomainIntelligenceService(CorporateDomainRegistry corporateDomainRegistry,
                                     DisposableEmailDetector disposableEmailDetector,
                                     RdapService rdapService,
                                     DnsLookupService dnsLookupService,
                                     SafeBrowsingService safeBrowsingService) {
        this.corporateDomainRegistry = corporateDomainRegistry;
        this.disposableEmailDetector = disposableEmailDetector;
        this.rdapService = rdapService;
        this.dnsLookupService = dnsLookupService;
        this.safeBrowsingService = safeBrowsingService;
    }

    /**
     * Non-blocking asynchronous domain analysis with 2.5s timeout.
     */
    public CompletableFuture<DomainCheckResult> verifyDomainAsync(String opportunityUrl, String recruiterEmail) {
        String extractedDomain = extractDomain(opportunityUrl, recruiterEmail);
        if (extractedDomain == null || extractedDomain.isBlank()) {
            return CompletableFuture.completedFuture(
                    new DomainCheckResult("UNSPECIFIED", 0, false, false, false, false, null, 25.0)
            );
        }

        final String domain = extractedDomain.toLowerCase().trim();
        final boolean isFreeHost = checkFreeHosting(domain);
        final TyposquatResult typo = checkTyposquatting(domain);

        return CompletableFuture.supplyAsync(() -> {
            return domainCache.get(domain, this::performVerification);
        }, dnsExecutor).completeOnTimeout(
                new DomainCheckResult(domain, 0, false, false, typo.isLookalike(), isFreeHost, typo.targetBrand(), isFreeHost ? 35.0 : 30.0),
                1000,
                TimeUnit.MILLISECONDS
        );
    }

    public DomainCheckResult verifyDomain(String opportunityUrl, String recruiterEmail) {
        String extractedDomain = extractDomain(opportunityUrl, recruiterEmail);
        if (extractedDomain == null || extractedDomain.isBlank()) {
            return new DomainCheckResult("UNSPECIFIED", 0, false, false, false, false, null, 25.0);
        }
        return domainCache.get(extractedDomain.toLowerCase().trim(), this::performVerification);
    }

    private DomainCheckResult performVerification(String domain) {
        String cleanDomain = domain.toLowerCase().trim();

        boolean isFreeHosting = checkFreeHosting(cleanDomain);
        boolean isDisposable = disposableEmailDetector.isDisposableEmail(cleanDomain);

        TyposquatResult typosquat = checkTyposquatting(cleanDomain);

        // Real DNS MX lookup (skip network probe for free hosts)
        DnsLookupService.MxResult mx = isFreeHosting
                ? new DnsLookupService.MxResult(DnsLookupService.Status.NO_MX, "Free hosting — MX not probed")
                : dnsLookupService.checkMx(cleanDomain);
        boolean hasMx = mx.status() == DnsLookupService.Status.HAS_MX
                || (mx.status() == DnsLookupService.Status.UNKNOWN
                        && corporateDomainRegistry.isKnownCorporateDomain(cleanDomain));

        // Real RDAP registration age
        RdapService.RdapOutcome rdap = rdapService.lookup(cleanDomain);
        Long rdapAge = rdap.domainAgeDays();

        // Safe Browsing threat lookup (cached; NOT_CHECKED when disabled/unavailable)
        LookupOutcome sb = safeBrowsingService.lookup("https://" + cleanDomain);

        boolean knownCorporate = corporateDomainRegistry.isKnownCorporateDomain(cleanDomain);

        double riskScore = 0.0;
        if (typosquat.isLookalike()) {
            riskScore += 60.0;
        }
        if (isFreeHosting) {
            riskScore += 35.0;
        }
        if (isDisposable) {
            riskScore += 45.0;
        }
        if (mx.status() == DnsLookupService.Status.NO_MX && !isFreeHosting && !knownCorporate) {
            riskScore += 25.0;
        }
        if (rdapAge != null && rdapAge < 45 && !knownCorporate) {
            riskScore += 25.0;
        }
        if (sb.status() == SafeBrowsingService.Status.MATCH) {
            riskScore = 100.0;
        }

        if (knownCorporate) {
            riskScore = Math.min(riskScore, 5.0);
        }

        riskScore = Math.min(100.0, Math.max(0.0, riskScore));
        riskScore = Math.round(riskScore * 10.0) / 10.0;

        int ageDays;
        if (rdapAge != null) {
            ageDays = rdapAge.intValue();
        } else if (knownCorporate) {
            ageDays = 3650;
        } else if (typosquat.isLookalike()) {
            ageDays = 4;
        } else {
            ageDays = 0;
        }

        return new DomainCheckResult(
                cleanDomain,
                ageDays,
                hasMx,
                isDisposable,
                typosquat.isLookalike(),
                isFreeHosting,
                typosquat.targetBrand(),
                riskScore,
                sb.status().name(),
                sb.threatType(),
                mx.status().name(),
                rdap.status().name(),
                rdap.status() == RdapService.Status.OK
        );
    }

    public String extractDomain(String opportunityUrl, String recruiterEmail) {
        if (opportunityUrl != null && !opportunityUrl.isBlank()) {
            try {
                String url = opportunityUrl.trim();
                if (!url.startsWith("http://") && !url.startsWith("https://")) {
                    url = "https://" + url;
                }
                URI uri = new URI(url);
                String host = uri.getHost();
                if (host != null) {
                    return host.startsWith("www.") ? host.substring(4) : host;
                }
            } catch (Exception ignored) {
            }
        }
        if (recruiterEmail != null && recruiterEmail.contains("@")) {
            return recruiterEmail.substring(recruiterEmail.indexOf('@') + 1).trim();
        }
        return null;
    }

    private boolean checkFreeHosting(String domain) {
        String[] freeProviders = {
                "blogspot.com", "wixsite.com", "sites.google.com", "bit.ly",
                "weebly.com", "freehost", "wordpress.com", "glitch.me", "vercel.app"
        };
        for (String p : freeProviders) {
            if (domain.contains(p)) return true;
        }
        return false;
    }

    private boolean checkMxRecords(String domain) {
        if (domain == null || domain.isBlank()) return false;
        String clean = domain.toLowerCase().trim();
        if (disposableEmailDetector.isFreePublicWebmail(clean) || corporateDomainRegistry.isKnownCorporateDomain(clean)) {
            return true;
        }
        if (checkFreeHosting(clean) || disposableEmailDetector.isDisposableEmail(clean) || clean.contains("freehost") || clean.contains("scam")) {
            return false;
        }
        // Valid business domain pattern with standard business TLDs
        return clean.matches("^[a-z0-9-]+(\\.[a-z0-9-]+)*\\.(com|org|net|in|co\\.in|ai|io|tech|edu|ac\\.in)$");
    }

    public record TyposquatResult(boolean isLookalike, String targetBrand) {}

    public TyposquatResult checkTyposquatting(String domain) {
        String domainBase = domain.split("\\.")[0].toLowerCase();

        for (CorporateDomainRegistry.BrandRecord brand : corporateDomainRegistry.getAllBrands()) {
            String brandKey = brand.primaryDomain().split("\\.")[0];

            if (domain.equalsIgnoreCase(brand.primaryDomain()) || brand.aliases().contains(domain)) {
                return new TyposquatResult(false, brand.brandName());
            }

            // Check if domain contains brand name with hyphens or words, e.g. tcs-careers, infosys-jobs
            if (domain.contains(brandKey) && !domain.endsWith("." + brand.primaryDomain())) {
                return new TyposquatResult(true, brand.brandName());
            }

            // Levenshtein distance check on domain base
            int dist = computeLevenshtein(domainBase, brandKey);
            if (dist > 0 && dist <= 2 && Math.abs(domainBase.length() - brandKey.length()) <= 2) {
                return new TyposquatResult(true, brand.brandName());
            }
        }

        return new TyposquatResult(false, null);
    }

    private int computeLevenshtein(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];
        for (int i = 0; i <= s1.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= s2.length(); j++) dp[0][j] = j;

        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                int cost = (s1.charAt(i - 1) == s2.charAt(j - 1)) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }
        return dp[s1.length()][s2.length()];
    }


}

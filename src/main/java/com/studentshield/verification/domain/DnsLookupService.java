package com.studentshield.verification.domain;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.naming.directory.DirContext;
import javax.naming.directory.InitialDirContext;
import java.time.Duration;
import java.util.Hashtable;

/**
 * Real DNS MX-record lookups via JNDI DNS. Replaces the previous regex-based
 * guess. A DNS failure is reported as unknown, not as a fraud signal.
 */
@Service
public class DnsLookupService {

    private static final Logger log = LoggerFactory.getLogger(DnsLookupService.class);

    private final Cache<String, Boolean> mxCache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofHours(6))
            .maximumSize(5000)
            .build();

    public enum Status { HAS_MX, NO_MX, UNKNOWN }

    public record MxResult(Status status, String detail) {}

    public boolean isEnabled() {
        return true;
    }

    public MxResult checkMx(String domain) {
        if (domain == null || domain.isBlank()) {
            return new MxResult(Status.UNKNOWN, "No domain supplied");
        }
        String clean = domain.toLowerCase().trim();
        Boolean cached = mxCache.getIfPresent(clean);
        if (cached != null) {
            return new MxResult(cached ? Status.HAS_MX : Status.NO_MX, cached ? "MX records found (cached)" : "No MX records (cached)");
        }

        try {
            Hashtable<String, String> env = new Hashtable<>();
            env.put("java.naming.factory.initial", "com.sun.jndi.dns.DnsContextFactory");
            env.put("java.naming.provider.url", "dns://8.8.8.8,dns://1.1.1.1");
            DirContext ctx = new InitialDirContext(env);
            var attrs = ctx.getAttributes(clean, new String[]{"MX"});
            javax.naming.directory.Attribute mx = attrs.get("MX");
            boolean hasMx = mx != null && mx.size() > 0;
            mxCache.put(clean, hasMx);
            return new MxResult(hasMx ? Status.HAS_MX : Status.NO_MX,
                    hasMx ? "MX records found" : "Domain publishes no mail exchange records");
        } catch (Exception e) {
            log.debug("MX lookup failed for {}: {}", clean, e.getMessage());
            return new MxResult(Status.UNKNOWN, "DNS lookup failed — result unknown");
        }
    }
}

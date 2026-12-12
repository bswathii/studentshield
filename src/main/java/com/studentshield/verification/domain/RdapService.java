package com.studentshield.verification.domain;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.HttpURLConnection;
import java.net.URL;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * ICANN RDAP domain registration lookup. Extracts the real creation date so
 * domain age is no longer estimated. Public endpoint, no API key required.
 */
@Service
public class RdapService {

    private static final Logger log = LoggerFactory.getLogger(RdapService.class);

    // RDAP bootstrapped servers for common TLDs
    private static final String RDAP_COM = "https://rdap.verisign.com/com/v1/domain/";
    private static final String RDAP_NET = "https://rdap.verisign.com/net/v1/domain/";
    private static final String RDAP_IN = "https://registry.in/rdap/domain/";
    private static final String RDAP_FALLBACK = "https://rdap.org/domain/";

    private final Cache<String, RdapOutcome> cache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofHours(24))
            .maximumSize(5000)
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    public enum Status { OK, NO_RECORD, UNAVAILABLE, ERROR, NOT_APPLICABLE }

    public record RdapOutcome(Status status, Long domainAgeDays, String registrar, LocalDate registrationDate) {}

    public boolean isEnabled() {
        return true;
    }

    public RdapOutcome lookup(String domain) {
        if (domain == null || domain.isBlank()) {
            return new RdapOutcome(Status.NOT_APPLICABLE, null, null, null);
        }
        String clean = domain.toLowerCase().trim();
        RdapOutcome cached = cache.getIfPresent(clean);
        if (cached != null) {
            return cached;
        }

        RdapOutcome outcome = fetchRegistrationData(clean);
        // Cache successes and definitive no-records; never cache failures
        if (outcome.status() == Status.OK || outcome.status() == Status.NO_RECORD) {
            cache.put(clean, outcome);
        }
        return outcome;
    }

    private RdapOutcome fetchRegistrationData(String domain) {
        String[] endpoints = endpointsFor(domain);
        for (String endpoint : endpoints) {
            try {
                String body = httpGet(endpoint + domain);
                if (body == null) {
                    continue;
                }
                JsonNode root = mapper.readTree(body);
                JsonNode events = root.path("events");
                LocalDate registrationDate = null;
                String registrar = root.path("entities").findValue("fullName") != null
                        ? root.path("entities").get(0).path("vcardArray").path(1).get(0).path(3).asText(null)
                        : null;

                if (events.isArray()) {
                    for (JsonNode event : events) {
                        if ("registration".equalsIgnoreCase(event.path("eventAction").asText())) {
                            registrationDate = LocalDate.parse(
                                    event.path("eventDate").asText().substring(0, 10),
                                    DateTimeFormatter.ISO_LOCAL_DATE);
                        }
                    }
                }

                if (registrationDate == null) {
                    return new RdapOutcome(Status.NO_RECORD, null, registrar, null);
                }
                long ageDays = Duration.between(
                        registrationDate.atStartOfDay(ZoneId.of("UTC")),
                        Instant.now().atZone(ZoneId.of("UTC")).toInstant()).toDays();
                return new RdapOutcome(Status.OK, ageDays, registrar, registrationDate);
            } catch (Exception e) {
                log.debug("RDAP lookup at {} failed: {}", endpoint, e.getMessage());
            }
        }
        return new RdapOutcome(Status.UNAVAILABLE, null, null, null);
    }

    private String[] endpointsFor(String domain) {
        String lower = domain.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".com")) {
            return new String[]{RDAP_COM, RDAP_FALLBACK};
        }
        if (lower.endsWith(".net")) {
            return new String[]{RDAP_NET, RDAP_FALLBACK};
        }
        if (lower.endsWith(".in") || lower.endsWith(".co.in")) {
            return new String[]{RDAP_IN, RDAP_FALLBACK};
        }
        return new String[]{RDAP_FALLBACK};
    }

    private String httpGet(String urlStr) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(4000);
        conn.setRequestProperty("Accept", "application/rdap+json");
        int code = conn.getResponseCode();
        if (code == 404) {
            return null;
        }
        if (code != 200) {
            throw new IllegalStateException("RDAP HTTP " + code);
        }
        try (var is = conn.getInputStream();
             var br = new java.io.BufferedReader(new java.io.InputStreamReader(is, java.nio.charset.StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        }
    }
}

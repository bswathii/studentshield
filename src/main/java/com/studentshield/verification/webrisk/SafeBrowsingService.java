package com.studentshield.verification.webrisk;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;
import java.net.URL;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.List;
import java.util.Set;

/**
 * Google Safe Browsing v4 threatMatches:find lookup with response cache.
 * A threat match is a strong negative signal; no match is NOT proof of safety.
 */
@Service
public class SafeBrowsingService {

    private static final Logger log = LoggerFactory.getLogger(SafeBrowsingService.class);

    private static final String ENDPOINT = "https://safebrowsing.googleapis.com/v4/threatMatches:find";

    private static final Set<String> PRIVATE_HOST_SUFFIXES = Set.of(
            "localhost", "local", "internal", "home", "lan", "intranet"
    );

    private final Cache<String, LookupOutcome> cache = Caffeine.newBuilder()
            .expireAfterWrite(Duration.ofHours(1))
            .maximumSize(5000)
            .build();

    private final String apiKey;
    private final boolean enabled;
    private final ObjectMapper mapper = new ObjectMapper();

    public SafeBrowsingService(
            @Value("${studentshield.safe-browsing.api-key:}") String apiKey,
            @Value("${studentshield.safe-browsing.enabled:false}") boolean enabled) {
        this.apiKey = apiKey;
        this.enabled = enabled;
    }

    public enum Status { MATCH, NO_MATCH, NOT_CHECKED, UNAVAILABLE, ERROR }

    public record LookupOutcome(Status status, String threatType, String cacheDurationSeconds) {}

    public boolean isConfigured() {
        return enabled && apiKey != null && !apiKey.isBlank();
    }

    public LookupOutcome lookup(String url) {
        if (url == null || url.isBlank()) {
            return new LookupOutcome(Status.NOT_CHECKED, null, null);
        }
        if (!isConfigured()) {
            return new LookupOutcome(Status.NOT_CHECKED, null, null);
        }
        String normalized = url.trim();
        LookupOutcome cached = cache.getIfPresent(normalized);
        if (cached != null) {
            return cached;
        }
        if (!isPublicHttpUrl(normalized)) {
            LookupOutcome invalid = new LookupOutcome(Status.NOT_CHECKED, null, null);
            cache.put(normalized, invalid);
            return invalid;
        }

        try {
            String payload = mapper.writeValueAsString(new SafeBrowsingRequest());
            HttpURLConnection conn = openPost(ENDPOINT + "?key=" + apiKey, payload);
            int code = conn.getResponseCode();
            String body = readBody(conn, code);

            if (code == 200) {
                JsonNode root = mapper.readTree(body);
                JsonNode matches = root.path("matches");
                LookupOutcome outcome;
                long ttlSeconds = 300;
                if (matches.isArray() && !matches.isEmpty()) {
                    String threatType = matches.get(0).path("threatType").asText("UNKNOWN");
                    outcome = new LookupOutcome(Status.MATCH, threatType, null);
                } else {
                    outcome = new LookupOutcome(Status.NO_MATCH, null, null);
                }
                cache.put(normalized, outcome);
                return outcome;
            } else if (code == 429) {
                log.warn("Safe Browsing rate limited (429)");
                return new LookupOutcome(Status.UNAVAILABLE, null, null);
            } else {
                log.warn("Safe Browsing returned HTTP {}", code);
                return new LookupOutcome(Status.ERROR, null, null);
            }
        } catch (Exception e) {
            log.warn("Safe Browsing lookup failed: {}", e.getMessage());
            return new LookupOutcome(Status.UNAVAILABLE, null, null);
        }
    }

    private boolean isPublicHttpUrl(String url) {
        try {
            URI uri = new URI(url);
            String scheme = uri.getScheme();
            if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
                return false;
            }
            String host = uri.getHost();
            if (host == null || host.isBlank()) {
                return false;
            }
            String lower = host.toLowerCase();
            if (PRIVATE_HOST_SUFFIXES.contains(lower) || lower.equals("127.0.0.1") || lower.startsWith("169.254")
                    || lower.startsWith("10.") || lower.startsWith("192.168.") || lower.contains("resolution-of-ssrf")
                    || lower.startsWith("0.")) {
                return false;
            }
            // 172.16.0.0/12
            try {
                byte[] ip = InetAddress.getByName(host).getAddress();
                if (ip[0] == 10 || ip[0] == (byte) 127 || (ip[0] == (byte) 172 && (ip[1] & 0xF0) == 16)
                        || (ip[0] == (byte) 192 && ip[1] == (byte) 168) || (ip[0] == (byte) 169 && ip[1] == (byte) 254)) {
                    return false;
                }
            } catch (UnknownHostException ignored) {
                // public DNS will resolve later; Safe Browsing accepts unresolvable public hostnames
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private HttpURLConnection openPost(String urlStr, String payload) throws Exception {
        URL url = new URL(urlStr);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setConnectTimeout(3000);
        conn.setReadTimeout(4000);
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json");
        try (var os = conn.getOutputStream()) {
            os.write(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        }
        return conn;
    }

    private String readBody(HttpURLConnection conn, int code) throws Exception {
        try (var is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
             var br = new java.io.BufferedReader(new java.io.InputStreamReader(is, java.nio.charset.StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        }
    }

    // ── Safe Browsing v4 request shapes ─────────────────────────────────────
    static class SafeBrowsingRequest {
        public ClientInfo client = new ClientInfo();
        public ThreatInfo threatInfo = new ThreatInfo();
    }

    static class ClientInfo {
        public String clientId = "studentshield";
        public String clientVersion = "1.0.0";
    }

    static class ThreatInfo {
        public List<String> threatTypes = List.of("MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION");
        public List<String> platformTypes = List.of("ANY_PLATFORM");
        public List<String> threatEntryTypes = List.of("URL");
        public List<ThreatEntry> threatEntries = List.of(new ThreatEntry());
    }

    static class ThreatEntry {
        public String url;
    }
}

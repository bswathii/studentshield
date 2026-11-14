package com.studentshield.verification.reputation;

import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class CorporateDomainRegistry {

    public record BrandRecord(String brandName, String primaryDomain, Set<String> aliases) {}

    private static final Map<String, BrandRecord> BRAND_MAP = new HashMap<>();

    static {
        register("tcs", "Tata Consultancy Services", "tcs.com", Set.of("tataconsultancyservices.com"));
        register("infosys", "Infosys Limited", "infosys.com", Set.of("infosysbpm.com"));
        register("wipro", "Wipro Technologies", "wipro.com", Set.of("wiprocareers.com"));
        register("hcl", "HCL Technologies", "hcltech.com", Set.of("hcl.com"));
        register("techmahindra", "Tech Mahindra", "techmahindra.com", Set.of("mahindra.com"));
        register("cognizant", "Cognizant", "cognizant.com", Set.of());
        register("accenture", "Accenture", "accenture.com", Set.of());
        register("amazon", "Amazon", "amazon.com", Set.of("amazon.in", "amazon.jobs"));
        register("google", "Google", "google.com", Set.of("google.co.in", "careers.google.com"));
        register("microsoft", "Microsoft", "microsoft.com", Set.of("careers.microsoft.com"));
        register("flipkart", "Flipkart", "flipkart.com", Set.of("flipkartcareers.com"));
        register("swiggy", "Swiggy", "swiggy.in", Set.of());
        register("zomato", "Zomato", "zomato.com", Set.of());
        register("razorpay", "Razorpay", "razorpay.com", Set.of());
        register("zerodha", "Zerodha", "zerodha.com", Set.of());
        register("paytm", "Paytm", "paytm.com", Set.of("one97.com"));
        register("phonepe", "PhonePe", "phonepe.com", Set.of());
        register("cred", "CRED", "cred.club", Set.of());
        register("jio", "Jio Platforms", "jio.com", Set.of("reliancedigital.in"));
        register("lnt", "Larsen & Toubro", "larsentoubro.com", Set.of("lntinfotech.com"));
    }

    private static void register(String key, String brandName, String primaryDomain, Set<String> aliases) {
        BRAND_MAP.put(key.toLowerCase(), new BrandRecord(brandName, primaryDomain.toLowerCase(), aliases));
    }

    public Optional<BrandRecord> findByBrandKey(String key) {
        if (key == null) return Optional.empty();
        return Optional.ofNullable(BRAND_MAP.get(key.toLowerCase()));
    }

    public Collection<BrandRecord> getAllBrands() {
        return Collections.unmodifiableCollection(BRAND_MAP.values());
    }

    public boolean isKnownCorporateDomain(String domain) {
        if (domain == null) return false;
        String clean = domain.toLowerCase().trim();
        for (BrandRecord b : BRAND_MAP.values()) {
            if (b.primaryDomain().equalsIgnoreCase(clean) || b.aliases().contains(clean)) {
                return true;
            }
        }
        return false;
    }
}

package com.studentshield.verification.reputation;

import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class DisposableEmailDetector {

    private static final Set<String> FREE_PUBLIC_WEBMAIL = Set.of(
            "gmail.com", "yahoo.com", "yahoo.co.in", "outlook.com", "hotmail.com",
            "rediffmail.com", "icloud.com", "protonmail.com", "zoho.com", "aol.com"
    );

    private static final Set<String> DISPOSABLE_TEMP_EMAIL = Set.of(
            "tempmail.com", "10minutemail.com", "guerrillamail.com", "mailinator.com",
            "throwawaymail.com", "temp-mail.org", "fakeinbox.com", "getairmail.com",
            "dispostable.com", "yopmail.com", "trashmail.com"
    );

    public boolean isFreePublicWebmail(String domain) {
        if (domain == null) return false;
        return FREE_PUBLIC_WEBMAIL.contains(domain.toLowerCase().trim());
    }

    public boolean isDisposableEmail(String domain) {
        if (domain == null) return false;
        return DISPOSABLE_TEMP_EMAIL.contains(domain.toLowerCase().trim());
    }
}

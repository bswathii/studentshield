package com.studentshield.detection.rules;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Catalog of 30 Explainable Heuristic Rules tailored to the Indian higher-education context.
 * Complies with Senior Engineering Audit: Pre-compiled regexes with token window constraints.
 */
public class RuleCatalog {

    public record RuleDefinition(
            String code,
            String name,
            String severity, // CRITICAL, HIGH, MEDIUM, LOW
            int weight,
            Pattern pattern,
            String explanation
    ) {}

    private static final Map<String, RuleDefinition> RULES = new LinkedHashMap<>();

    static {
        // R01: Upfront Registration Fee (Weight 35, CRITICAL)
        addRule("R01", "Upfront Registration / Processing Fee", "CRITICAL", 35,
                "(?i)\\b(registration\\s*(?:fee|charge|amount)|processing\\s*(?:fee|charge|cost)|nominal\\s*(?:fee|charge|deposit)|entry\\s*fee|application\\s*fee)\\b",
                "Mentions upfront registration or processing fees prior to joining or receiving offer.");

        // R02: Mandatory Paid Training (Weight 25, HIGH)
        addRule("R02", "Mandatory Paid Training / Course", "HIGH", 25,
                "(?i)\\b(paid\\s*training|training\\s*(?:fee|cost|charge|deposit)|mandatory\\s*(?:course|bootcamp|masterclass)\\s*(?:fee|payment)|pay\\s*(?:for|to)\\s*training)\\b",
                "Demands payment for mandatory onboarding training or courses before stipend release.");

        // R03: Refundable Laptop Deposit (Weight 35, CRITICAL)
        addRule("R03", "Refundable Laptop / Equipment Deposit", "CRITICAL", 35,
                "(?i)\\b(refundable\\s*(?:security\\s*deposit|laptop\\s*deposit)|laptop\\s*(?:courier|insurance|shipping)\\s*(?:charge|fee)|transit\\s*(?:charge|deposit))\\b",
                "Requests deposit money claiming it is for company laptop courier, insurance, or equipment transit.");

        // R04: Unofficial Payment Method (Weight 30, CRITICAL)
        addRule("R04", "Unofficial Payment Channel (UPI / Crypto)", "CRITICAL", 30,
                "(?i)\\b([a-zA-Z0-9.\\-_]{2,256}@(okaxis|okhdfcbank|oksbi|paytm|ybl|ibl|axl|kotak|barodampay)|gpay\\s*number|phonepe\\s*number|paytm\\s*qr|usdt|crypto\\s*deposit|bitcoin\\s*wallet)\\b",
                "Requests payments through personal UPI handles, mobile phone numbers, or cryptocurrency wallets.");

        // R05: Unrealistic Wage Promise (Weight 20, MEDIUM)
        addRule("R05", "Unrealistic Wage / Effort Mismatch", "MEDIUM", 20,
                "(?i)\\b(earn\\s*(?:rs\\.?|inr|₹)?\\s*[2-9]\\d{3,5}\\s*(?:daily|per\\s*day)|\\d{4,5}\\s*(?:daily|per\\s*day)\\b|30\\s*minutes?\\s*work|part-?time\\s*(?:earn\\s*up\\s*to|daily\\s*income))\\b",
                "Promises exaggerated daily returns (e.g., ₹2000-5000/day) for low-skill micro-tasks.");

        // R06: Pre-Offer Bank Transfer (Weight 30, CRITICAL)
        addRule("R06", "Pre-Offer Direct Bank Transfer Demand", "CRITICAL", 30,
                "(?i)\\b(transfer\\s*(?:to|via)\\s*(?:neft|imps|rtgs|account\\s*number)|ifsc\\s*code[:\\s]+[a-z]{4}0[a-z0-9]{6}|bank\\s*account\\s*transfer\\s*before)\\b",
                "Direct NEFT/IMPS demand into bank account before verified onboarding or interviews.");

        // R07: Paid ID / Selection Kit (Weight 20, HIGH)
        addRule("R07", "Paid ID Badge / Welcome Kit Fee", "HIGH", 20,
                "(?i)\\b(id\\s*card\\s*(?:fee|charge)|welcome\\s*(?:kit|badge|t-?shirt)\\s*(?:fee|charge)|selection\\s*kit|onboarding\\s*materials?\\s*(?:fee|cost))\\b",
                "Charges candidate for basic employment paraphernalia like identity cards, badges, or uniform kits.");

        // R08: Document Release / Certificate Fee (Weight 35, CRITICAL)
        addRule("R08", "Document Release / Certificate Ransom", "CRITICAL", 35,
                "(?i)\\b(pay\\s*(?:to|for)\\s*(?:release|issue|get)\\s*(?:certificate|lor|noc|experience\\s*letter)|document\\s*processing\\s*fee\\s*for\\s*certificate)\\b",
                "Demands extortionate fees from students to release their internship certificate or NOC.");

        // R09: Chat-Only Recruitment (Weight 20, HIGH)
        addRule("R09", "Chat-Only Recruitment Channel", "HIGH", 20,
                "(?i)\\b(interview\\s*(?:on|via)\\s*(?:telegram|whatsapp)|contact\\s*hr\\s*(?:strictly|only)?\\s*on\\s*telegram|telegram\\s*id\\s*@[a-z0-9_]{3,30})\\b",
                "Conducts candidate screening or recruitment exclusively through Telegram or WhatsApp chats.");

        // R10: Public Mail for MNC Brand (Weight 25, HIGH)
        addRule("R10", "Public Webmail Impersonating Enterprise Brand", "HIGH", 25,
                "(?i)\\b(tcs|infosys|wipro|amazon|google|microsoft|cognizant|accenture|hcl|paytm)[a-z0-9._\\-]*@(gmail\\.com|yahoo\\.com|outlook\\.com|rediffmail\\.com|hotmail\\.com)\\b",
                "Recruiter claims affiliation with top MNCs but uses a free public email account.");

        // R11: Artificial Urgency (Weight 15, MEDIUM)
        addRule("R11", "Artificial Urgency & High-Pressure Tactics", "MEDIUM", 15,
                "(?i)\\b(expires?\\s*in\\s*[1-6]\\s*hours?|valid\\s*(?:for|only)\\s*today|hurry\\s*up|limited\\s*slots?\\s*remaining|only\\s*[1-5]\\s*seats?\\s*left)\\b",
                "Uses psychological pressure and strict deadlines to coerce quick student action without due diligence.");

        // R12: Suspicious Phone Prefix (Weight 15, MEDIUM)
        addRule("R12", "Suspicious Foreign / VOIP Virtual Prefix", "MEDIUM", 15,
                "(?i)\\b\\+(?!91)(1|44|62|234|254|880|92|977)\\s*\\d{7,12}\\b",
                "Recruiter uses international non-Indian dial code for Indian domestic internship postings.");

        // R13: Missing Physical Address (Weight 10, LOW)
        addRule("R13", "Missing Physical Corporate Address", "LOW", 10,
                "(?i)\\b(virtual\\s*pan-?india|no\\s*physical\\s*office|100%\\s*virtual\\s*entity|address\\s*not\\s*disclosed)\\b",
                "No verifiable corporate street address or geographical footprint provided.");

        // R14: Zero-Interview Selection (Weight 25, HIGH)
        addRule("R14", "Instant Selection Without Interview", "HIGH", 25,
                "(?i)\\b(direct\\s*selection\\s*without\\s*interview|no\\s*interview\\s*(?:needed|required|call)|selected\\s*based\\s*on\\s*resume\\s*without\\s*assessment|instant\\s*appointment\\s*letter)\\b",
                "Offers internship or high salary without technical screening, rounds, or assessments.");

        // R15: Aggressive Channel Shift (Weight 15, MEDIUM)
        addRule("R15", "Aggressive Channel Shift to Private Groups", "MEDIUM", 15,
                "(?i)\\b(join\\s*(?:our)?\\s*(?:vip\\s*)?(?:telegram|whatsapp)\\s*(?:group|channel)|t\\.me\\/[a-z0-9_]{4,32}|chat\\.whatsapp\\.com\\/[a-z0-9]{16,24})\\b",
                "Immediately diverts students from job boards to anonymous private group chats.");

        // R16: Typosquatting Domain (Weight 35, CRITICAL)
        addRule("R16", "Typosquatted Brand Domain Match", "CRITICAL", 35,
                "(?i)\\b([a-z0-9-]+\\b(?:tcs|infosys|wipro|amazon|google|flipkart|paytm)[a-z0-9-]*\\.(?:co|net|org|xyz|top|biz|info|in|site|online))\\b",
                "Domain mimics enterprise brands with hyphens and alternative TLDs (e.g., tcs-careers-in.com).");

        // R17: Newly Created Domain (Weight 25, HIGH)
        addRule("R17", "Newly Registered Domain Anomaly", "HIGH", 25,
                "(?i)\\b(domain_age_under_45_days)\\b",
                "Domain registered within the last 45 days, common in ephemeral fraud rings.");

        // R18: Missing MX / SPF Records (Weight 20, HIGH)
        addRule("R18", "Missing DNS Mail Exchange (MX) Records", "HIGH", 20,
                "(?i)\\b(dns_mx_lookup_failed)\\b",
                "Domain cannot receive legitimate corporate correspondence due to missing DNS MX records.");

        // R19: Free Subdomain Hosting (Weight 20, HIGH)
        addRule("R19", "Free Web Hosting / Link Shortener Subdomain", "HIGH", 20,
                "(?i)\\b([a-z0-9-]+\\.(blogspot\\.com|wixsite\\.com|sites\\.google\\.com|bit\\.ly|weebly\\.com|freehost[0-9]*\\.in))\\b",
                "Careers application hosted on free website builders or URL shorteners instead of custom enterprise domain.");

        // R20: Registrant Discrepancy (Weight 20, HIGH)
        addRule("R20", "Corporate Entity Registrant Discrepancy", "HIGH", 20,
                "(?i)\\b(registrant_entity_mismatch)\\b",
                "Registrant WHOIS name contradicts declared company entity.");

        // R21: Forged Accreditation (Weight 20, HIGH)
        addRule("R21", "Suspicious Government / Accreditation Claims", "HIGH", 20,
                "(?i)\\b(iso\\s*9001:2015\\s*govt\\s*msme|100%\\s*govt\\s*approved\\s*internship|aicte\\s*registered\\s*ghost|ministry\\s*approved\\s*job)\\b",
                "Uses exaggerated or fake government/MSME badges to fabricate false institutional legitimacy.");

        // R22: Stolen / Template Terms (Weight 15, MEDIUM)
        addRule("R22", "Copied Boilerplate / Generic Terms", "MEDIUM", 15,
                "(?i)\\b(lorem\\s*ipsum|standard\\s*generic\\s*terms\\s*apply|all\\s*rights\\s*reserved\\s*template)\\b",
                "Contains placeholder or copy-pasted generic text typical of scam landing pages.");

        // R23: Domain Redirect Hijack (Weight 25, HIGH)
        addRule("R23", "Deceptive Domain Redirection", "HIGH", 25,
                "(?i)\\b(domain_redirect_hijack)\\b",
                "Domain forwards candidate traffic to an unrelated third-party web location.");

        // R24: Premature Sensitive PII (Weight 25, HIGH)
        addRule("R24", "Premature Identity Document Scans (Aadhaar/PAN)", "HIGH", 25,
                "(?i)\\b(upload\\s*(?:clear\\s*color\\s*)?(?:aadhaar|pan\\s*card)|front\\s*and\\s*back\\s*copy\\s*of\\s*aadhaar|aadhaar\\s*card\\s*and\\s*cancelled\\s*cheque)\\b",
                "Demands high-risk government identity scans before interviews or verified corporate offers.");

        // R25: Blank Indemnity Bond (Weight 20, HIGH)
        addRule("R25", "Blank Promissory Note / Coercive Bond", "HIGH", 20,
                "(?i)\\b(blank\\s*(?:promissory\\s*note|stamp\\s*paper)|signed\\s*blank\\s*bond|indemnity\\s*bond\\s*of\\s*rs\\.?\\s*[1-9]\\d{4,6})\\b",
                "Pressures students into signing blank promissory notes or extortionate indemnity bonds.");

        // R26: Original Docs Surrender (Weight 35, CRITICAL)
        addRule("R26", "Demanding Surrender of Original Educational Certificates", "CRITICAL", 35,
                "(?i)\\b(deposit\\s*(?:your\\s*)?original\\s*(?:degree|marksheet|certificates?)|surrender\\s*original\\s*documents?|hand\\s*over\\s*original\\s*10th)\\b",
                "Illegal demand for candidate to hand over original academic marksheets as retention collateral.");

        // R27: OTP / Banking Credential (Weight 40, CRITICAL)
        addRule("R27", "Financial OTP / Banking Credential Solicitation", "CRITICAL", 40,
                "(?i)\\b(share\\s+(?:the\\s+)?(?:[\\w-]+\\s+){0,4}otp\\b|bank\\s*otp|net-?banking\\s*(?:password|credentials|login)|login\\s*credentials\\s*for\\s*salary\\s*account)\\b",
                "Requests sensitive bank OTPs, login passwords, or net-banking credentials under the guise of account setup.");

        // R28: Micro-Task Farming (Weight 25, HIGH)
        addRule("R28", "Task-Based Ponzi / YouTube Like Farm", "HIGH", 25,
                "(?i)\\b(like\\s*(?:and\\s*subscribe)?\\s*(?:youtube|video)|rate\\s*google\\s*(?:maps?|business)|screenshot\\s*of\\s*task|earn\\s*rs\\.?\\s*\\d+\\s*per\\s*(?:like|task)|vip\\s*pre-?paid\\s*task)\\b",
                "Typical YouTube like/subscribe task scam or prepaid task progression scam.");

        // R29: Pyramid Referral Scheme (Weight 20, HIGH)
        addRule("R29", "Pyramid / Forced Candidate Referral Quota", "HIGH", 20,
                "(?i)\\b(refer\\s*[2-9]\\d*\\s*(?:friends|batchmates|students)|referral\\s*(?:quota|scheme)\\s*to\\s*(?:qualify|unlock)|stipend\\s*only\\s*after\\s*referring)\\b",
                "Conditions stipend or certificate issuance on recruiting other student batchmates.");

        // R30: Low-Grade Forged Header (Weight 20, HIGH)
        addRule("R30", "Low-Grade Forged / Mismatched Headers", "HIGH", 20,
                "(?i)\\b(mismatched\\s*official\\s*fonts|blurred\\s*watermark|spelling\\s*errors\\s*in\\s*corporate\\s*header)\\b",
                "Visual or typographical anomalies indicating amateur forge work in offer documents.");
    }

    private static void addRule(String code, String name, String severity, int weight, String regex, String explanation) {
        RULES.put(code, new RuleDefinition(code, name, severity, weight, Pattern.compile(regex), explanation));
    }

    public static Map<String, RuleDefinition> getRules() {
        return Collections.unmodifiableMap(RULES);
    }

    public static RuleDefinition getRule(String code) {
        return RULES.get(code);
    }
}

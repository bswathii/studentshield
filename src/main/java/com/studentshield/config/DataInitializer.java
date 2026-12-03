package com.studentshield.config;

import com.studentshield.model.CommunityReport;
import com.studentshield.model.ReportEvidence;
import com.studentshield.repository.CommunityReportRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);
    private final CommunityReportRepository reportRepository;

    public DataInitializer(CommunityReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    @Override
    public void run(String... args) {
        if (reportRepository.count() > 0) {
            return;
        }

        log.info("Pre-seeding realistic community scam records...");

        CommunityReport r1 = new CommunityReport();
        r1.setCompanyName("Tata Consultancy Services (Impersonated)");
        r1.setScammerContact("studentfee.desk@paytm / 9876543210");
        r1.setScamCategory("ADVANCE_FEE_EXTORTION");
        r1.setLossAmountInr(1499.0);
        r1.setUpvoteCount(47);
        r1.setDescription("Received an email from hr-tcs-careers@gmail.com claiming I was selected for a Web Development internship. Demanded Rs 1,499 refundable laptop courier transit insurance to a personal Paytm UPI ID.");
        r1.setReportedUrl("http://tcs-careers-in.com/apply");
        r1.addEvidence(new ReportEvidence("SCREENSHOT", "https://cybercrime.gov.in/evidence/sample1.png", "Fake offer letter with TCS logo"));

        CommunityReport r2 = new CommunityReport();
        r2.setCompanyName("Global Media Digital Agency");
        r2.setScammerContact("Telegram: @hr_media_task_99");
        r2.setScamCategory("TASK_BASED_PONZI");
        r2.setLossAmountInr(5000.0);
        r2.setUpvoteCount(89);
        r2.setDescription("Offered Rs 3000/day part-time job for liking YouTube videos. Gave Rs 150 for first 3 likes, then demanded Rs 5,000 VIP deposit to unlock withdrawal. Stopped replying after payment.");
        r2.setReportedUrl("https://t.me/vip_tasks_india");
        r2.addEvidence(new ReportEvidence("TRANSACTION", "https://cybercrime.gov.in/evidence/sample2.png", "UPI transaction screenshot to Axis Bank merchant"));

        CommunityReport r3 = new CommunityReport();
        r3.setCompanyName("Infosys BPM Careers (Fake)");
        r3.setScammerContact("infosys.hiring.india@yahoo.com");
        r3.setScamCategory("BRAND_IMPERSONATION");
        r3.setLossAmountInr(2499.0);
        r3.setUpvoteCount(34);
        r3.setDescription("Fake career page hosted on wixsite. Required upfront Rs 2,499 biometric candidate registration fee before interview slot booking.");
        r3.setReportedUrl("https://infosys-careers.wixsite.com/hiring");
        r3.addEvidence(new ReportEvidence("LINK", "https://infosys-careers.wixsite.com/hiring", "Phishing landing page URL"));

        CommunityReport r4 = new CommunityReport();
        r4.setCompanyName("CloudTech Solutions Pan-India");
        r4.setScammerContact("WhatsApp: +91-9123456789");
        r4.setScamCategory("PII_HARVESTING");
        r4.setLossAmountInr(0.0);
        r4.setUpvoteCount(22);
        r4.setDescription("Direct selection without assessment. Demanded high-resolution color scans of Aadhaar Card (both sides), PAN Card, and signed blank bond paper before sending appointment letter.");
        r4.setReportedUrl("https://cloudtech-panindia.freehost1.in");
        r4.addEvidence(new ReportEvidence("CHAT", "https://cybercrime.gov.in/evidence/sample4.png", "WhatsApp chat transcript demanding identity scans"));

        CommunityReport r5 = new CommunityReport();
        r5.setCompanyName("AICTE Ghost Training Academy");
        r5.setScammerContact("UPI: placement.cell2026@kotak");
        r5.setScamCategory("CERTIFICATE_MILL");
        r5.setLossAmountInr(3499.0);
        r5.setUpvoteCount(61);
        r5.setDescription("Promised 6-month AICTE recognized internship certificate and Letter of Recommendation without attending any classes or doing tasks for Rs 3,499.");
        r5.setReportedUrl("https://aicte-ghost-internships.org");
        r5.addEvidence(new ReportEvidence("CERTIFICATE", "https://cybercrime.gov.in/evidence/sample5.png", "Sample forged certificate with fake barcode"));

        reportRepository.saveAll(List.of(r1, r2, r3, r4, r5));
        log.info("Pre-seeded 5 community scam reports.");
    }
}

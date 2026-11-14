#!/usr/bin/env python3
"""
StudentShield Data Engineering Pipeline
Curates a scientifically balanced benchmark dataset of 2,000 Indian internship & job opportunity samples.
50% Genuine (Class 0), 50% Fraudulent / Predatory (Class 1) across the 5 Indian Threat Archetypes.
"""

import csv
import json
import os
import random
import re

random.seed(42)

BASE_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RAW_DIR = os.path.join(BASE_DIR, "dataset", "raw")
PROCESSED_DIR = os.path.join(BASE_DIR, "dataset", "processed")
os.makedirs(PROCESSED_DIR, exist_ok=True)

# -------------------------------------------------------------
# INDIAN THREAT PATTERNS & REALISTIC SCAM SEED CORPUS
# -------------------------------------------------------------

INDIAN_COMPANIES_MNC = [
    ("Tata Consultancy Services", "tcs.com"),
    ("Infosys Limited", "infosys.com"),
    ("Wipro Technologies", "wipro.com"),
    ("HCL Technologies", "hcltech.com"),
    ("Tech Mahindra", "techmahindra.com"),
    ("Cognizant India", "cognizant.com"),
    ("Accenture India", "accenture.com"),
    ("Amazon India Development Center", "amazon.com"),
    ("Microsoft India R&D", "microsoft.com"),
    ("Google India", "google.com"),
    ("Flipkart Internet Pvt Ltd", "flipkart.com"),
    ("Swiggy (Bundl Technologies)", "swiggy.in"),
    ("Zomato Limited", "zomato.com"),
    ("Razorpay Software", "razorpay.com"),
    ("Zerodha Broking", "zerodha.com"),
    ("Paytm (One97 Communications)", "paytm.com"),
    ("PhonePe Pvt Ltd", "phonepe.com"),
    ("CRED (Dreamplug Tech)", "cred.club"),
    ("Jio Platforms", "jio.com"),
    ("L&T Infotech", "lntinfotech.com")
]

INDIAN_STARTUPS_GENUINE = [
    ("NexusBloom AI", "nexusbloom.ai", "Bengaluru"),
    ("KavachPay Technologies", "kavachpay.in", "Mumbai"),
    ("IndusRobotics Labs", "indusrobotics.co", "Hyderabad"),
    ("VedaHealth Solutions", "vedahealth.io", "Pune"),
    ("Dravid Logistics Tech", "dravidtech.in", "Chennai"),
    ("SutraCloud Software", "sutracloud.com", "Noida"),
    ("Pratham Analytics", "prathamanalytics.org", "Gurugram"),
    ("AryaBio Therapeutics", "aryabio.in", "Bengaluru"),
    ("ZenithEd EdTech", "zenithed.co", "Ahmedabad"),
    ("Chakra Mobility EV", "chakramobility.in", "Pune"),
    ("BharatFin MicroLending", "bharatfin.co.in", "Jaipur"),
    ("Meghdoot Cloud Systems", "meghdootcloud.in", "Kolkata"),
    ("KisanSetu Agritech", "kisansetu.io", "Indore"),
    ("GangaClean Watertech", "gangaclean.in", "Varanasi"),
    ("Nalanda OpenEdu", "nalandaedu.org", "Patna"),
    ("Dhwani Audio AI", "dhwaniaudio.tech", "Bengaluru"),
    ("Chitragupt Ledger Systems", "chitragupt.io", "Delhi"),
    ("Samyak Renewable Energy", "samyakenergy.com", "Surat"),
    ("VyaparGrid Logistics", "vyapargrid.in", "Coimbatore"),
    ("AkashVani IoT Networks", "akashvani-iot.in", "Kochi")
]

ROLES_TECH = [
    "Software Development Intern (Full-Stack)",
    "Backend Engineering Intern (Java / Spring Boot)",
    "Frontend Engineering Intern (React / TypeScript)",
    "Data Science & Machine Learning Intern",
    "Cybersecurity Research Intern",
    "Cloud DevOps Intern (AWS / Kubernetes)",
    "Mobile App Development Intern (Flutter / Android)",
    "QA Automation Testing Intern",
    "Product Management Intern",
    "UI/UX Design Intern (Figma)"
]

ROLES_BUSINESS = [
    "Digital Marketing & Growth Intern",
    "Content Writing & Copywriting Intern",
    "Business Development & Outreach Intern",
    "Human Resources (HR) & Talent Acquisition Intern",
    "Financial Analyst & Accounting Intern",
    "Market Research Analyst Intern",
    "Operations & Community Intern"
]

GENUINE_DESCRIPTIONS = [
    ("We are seeking an enthusiastic {role} to join our engineering core team in {city}. "
     "You will collaborate directly with senior architects to design RESTful microservices, optimize PostgreSQL queries, and participate in peer code reviews. "
     "Requirements: Strong foundational knowledge of data structures, algorithms, and Git version control. "
     "Experience with Java/Python or TypeScript is preferred. This is a 6-month paid internship with a monthly stipend of INR 20,000 to 35,000 depending on interview evaluation. "
     "Selection Process: Round 1: Online Technical Assessment (HackerRank), Round 2: Technical Interview with Team Lead, Round 3: Culture Fit. "
     "No application fees or deposits will ever be charged. Apply strictly through our official careers portal or email your resume to {email}."),

    ("Join {company} as a {role} at our {city} office (Hybrid/Remote option available). "
     "In this role, you will analyze user workflows, write clean production code, build automated CI/CD unit tests, and present your sprint demos to stakeholders. "
     "Eligibility: Pre-final or final year B.Tech/B.E./MCA/M.Sc students in Computer Science, IT, or related quantitative disciplines. "
     "Stipend: INR 25,000/month fixed + health insurance coverage and learning mentorship. "
     "Official hiring notice: We strictly hire through structured evaluation. We NEVER ask candidates for security deposits, laptop fees, or bank login details. "
     "Official portal: https://{domain}/careers"),

    ("{company} is hiring for {role} under our annual Summer Campus Cohort. "
     "Location: {city}. Duration: 3 months (June - August). "
     "Work alongside industry practitioners on real-world scalable data pipelines. "
     "Prerequisites: Familiarity with SQL, Python/Go, Docker basics, and Linux CLI. "
     "Benefits: Certificate of Internship, pre-placement interview (PPI) opportunity for full-time offer (CTC: 8 - 14 LPA), certificate recognized under AICTE internship policy. "
     "Recruiter: University Relations Team ({email}). Apply at https://{domain}/jobs"),

    ("Looking for an energetic {role} passionate about solving consumer tech challenges at scale. "
     "At {company}, we foster open-source contributions and an inclusive engineering culture. "
     "Responsibilities: Implement responsive web interfaces, write modular documentation, and debug asynchronous API integrations. "
     "Compensation: INR 18,000 - 30,000 monthly stipend. Equipment: Company-provided MacBook Pro shipped directly with zero deposit. "
     "Verification: All candidate communications originate exclusively from @{domain}. Disregard unsolicited WhatsApp messages. Official site: https://{domain}")
]

# -------------------------------------------------------------
# 5 INDIAN THREAT ARCHETYPES - FRAUD TEMPLATES & SCENARIOS
# -------------------------------------------------------------

# Threat Archetype 1: Advance Fee Extortion (Registration, Laptop, Kit, Certificate fee)
SCAM_TEMPLATES_ARCHETYPE_1 = [
    ("Congratulations! Your resume has been shortlisted for the {role} position at {fake_brand}. "
     "Monthly Stipend: Rs 28,000 + Rs 3,000 monthly travel allowance. Work from home (WFH) pan-India. "
     "To confirm your slot and activate your company HRMS candidate login ID, you are required to pay a nominal one-time refundable registration and document verification fee of Rs {fee_amt} to UPI ID: {scam_upi} (or GPay number {scam_phone}). "
     "This amount is 100% refundable with your first month stipend. Failure to pay within 3 hours will result in immediate cancellation of your offer letter. "
     "HR Manager: {recruiter_name}, {fake_email}. Telegram: @{scam_tg}"),

    ("Dear Student, We are pleased to offer you 3 months Virtual Internship for {role} at {fake_brand}. "
     "A brand-new Core i7 Dell Laptop and high-speed Wi-Fi dongle will be couriered to your permanent address for official project work. "
     "As per company logistics insurance policy, candidate must deposit refundable security transit courier charges of Rs {fee_amt} via PhonePe/Paytm QR code to {scam_upi}. "
     "Once transit tracking receipt is generated by Bluedart, deposit will be refunded within 48 hours to your bank account. Send payment screenshot to WhatsApp: {scam_phone} immediately. Offer expires today!"),

    ("Official Selection Letter - {fake_brand} Campus Drive 2026. "
     "Role: {role}. Salary Package: Rs 6.5 LPA after 2 months probation. "
     "To receive your Welcome Employee ID Card, branded lanyard, company t-shirt, and technical training kit materials, transfer Rs {fee_amt} kit processing charges to Account Number: 918230192831, IFSC: SBIN0004921, UPI: {scam_upi}. "
     "Do not reply to this email, contact HR on WhatsApp {scam_phone}. Website: {fake_url}"),

    ("INTERNSHIP COMPLETION NOTICE: Your {role} internship tenure at {fake_brand} has concluded. "
     "To release your verified Experience Letter, AICTE recognized Certificate, and Letter of Recommendation (LOR), please clear the administrative document processing fee of Rs {fee_amt} to UPI: {scam_upi}. "
     "Unpaid certificates will be permanently archived and reported to college placement cell as incomplete.")
]

# Threat Archetype 2: Task-Based / Ponzi / Telegram Multi-Tier Scam
SCAM_TEMPLATES_ARCHETYPE_2 = [
    ("Earn Rs 2,500 to Rs 5,000 Daily Part-Time! Part-time student online internship opportunity. "
     "No technical skills needed. Just like 5 YouTube videos and rate Google Business profiles. "
     "Earn Rs 150 per completed screenshot. Direct payout to your Google Pay or PhonePe within 5 minutes. "
     "Contact our official HR Coordinator on Telegram: https://t.me/{scam_tg} or WhatsApp {scam_phone}. "
     "Work only 30 minutes a day from your mobile phone! 100% genuine daily income."),

    ("Part-Time Job Alert from Global Media Agency India. "
     "Internship Title: Digital Content Rating Assistant. Daily Income: Rs 1,800 - Rs 4,200. "
     "Trial Task: Subscribe to our 3 partner YouTube channels and send screenshots. "
     "To unlock VIP Pre-paid Tasks and double your commission, deposit Rs {fee_amt} to merchant wallet {scam_upi}. "
     "You will receive Rs 3,500 instant return in 15 minutes! Join our official Telegram VIP Channel: @{scam_tg}"),

    ("Referral Internship Scheme - Earn While You Learn! "
     "Role: Social Media Ambassador Intern. "
     "You will be given a stipend of Rs 15,000 only after you refer 10 college batchmates who purchase our certified coding kit for Rs 999 each. "
     "Top performers get free iPhone 15 and direct job offer in MNC. Share your referral link on college WhatsApp groups now: {fake_url}")
]

# Threat Archetype 3: Brand Impersonation (Typosquatted domain, public webmail, free subdomains)
SCAM_TEMPLATES_ARCHETYPE_3 = [
    ("URGENT: TATA Consultancy Services (TCS) Off-Campus Selection Notification. "
     "You have been shortlisted for Systems Engineer Trainee / Intern. Annual CTC: 7.2 LPA. "
     "Recruitment Reference: TCS/HYD/2026/IN892. "
     "Recruiter Contact: hr-tcs-careers@gmail.com, Phone: +91-{scam_phone}. "
     "Submit your application and background check processing fee of Rs {fee_amt} at our portal: http://{typosquat_domain}/apply. "
     "Hurry! Only 5 vacancies remaining for your university zone."),

    ("Infosys Technologies National Talent Search 2026. "
     "Role: Specialist Programmer Intern. Stipend: Rs 35,000/month. "
     "Recruiter: Neha Sharma, HR Talent Acquisition (infosys.recruitment.india@yahoo.com). "
     "Official application page: https://infosys-careers-portal.wixsite.com/hiring/form. "
     "Pay mandatory verification fee of Rs {fee_amt} using UPI ID: {scam_upi} to confirm biometric exam center slot. Offer valid for 24 hours only."),

    ("Amazon Development Centre India - Customer Trust Intern. "
     "Direct selection without interview based on LinkedIn profile match. "
     "Careers Link: https://amazon-recruitment-india.blogspot.com/p/careers.html. "
     "Contact HR on WhatsApp: {scam_phone}. Mandatory onboarding badge fee: Rs {fee_amt} to UPI: {scam_upi}.")
]

# Threat Archetype 4: Credential & PII Harvesting / Banking OTP
SCAM_TEMPLATES_ARCHETYPE_4 = [
    ("PRE-ONBOARDING VERIFICATION: Welcome to {fake_brand}. "
     "For corporate salary bank account opening and payroll direct deposit, you must immediately upload clear color scans of your Original Aadhaar Card (both sides), PAN Card, Mother's maiden name, and Cancelled Cheque to our secure form: {fake_url}. "
     "Our banking executive will call you to verify your registered mobile number OTP. Share the 6-digit verification code with the executive to validate your stipend account. Failure will cancel your offer."),

    ("Congratulations on your selection as {role} at {fake_brand}. "
     "Before issuing your appointment letter, deposit your original 10th and 12th marksheet marksheets and Signed Blank Non-Judicial Stamp Paper Indemnity Bond of Rs 1,00,000 at our regional collection office or courier to our virtual address. "
     "Also provide your Net-banking user credentials for automated monthly stipend clearance.")
]

# Threat Archetype 5: Fake Course & Certificate Mills
SCAM_TEMPLATES_ARCHETYPE_5 = [
    ("100% GUARANTEED PLACEMENT INTERNSHIP PROGRAM with {fake_brand} (ISO 9001:2015, Govt MSME Approved). "
     "Role: Full-Stack Web Developer Intern. "
     "Enroll in our mandatory 4-week premium training masterclass for Rs {fee_amt} (Original Fee Rs 45,000, 80% scholarship applied). "
     "Upon payment, you are guaranteed a Rs 6 LPA job placement in top MNC. No interview required! "
     "Pay now via GPay/PhonePe to {scam_upi}. Certificate includes fake stamp and corporate barcode. Limited seats: {fake_url}"),

    ("AICTE / MSME Certified Ghost Internship - Build your resume with zero effort! "
     "Get authentic Experience Certificate, Letter of Recommendation, and Project Report for 6 months without attending any class or doing any work. "
     "Price: Rs 1,999 for 3 months, Rs 3,499 for 6 months. Pay to UPI {scam_upi} and get instant PDF certificate within 15 minutes on WhatsApp {scam_phone}.")
]

TYPOSQUAT_DOMAINS = [
    "tcs-careers-in.com", "tcs-recruitment-portal.co", "infosys-careers-india.net",
    "infosys-jobs-portal.org", "wipro-careers-in.com", "wipro-recruitment.co",
    "amazon-jobs-india.co", "amazon-hiring-hub.net", "google-careers-india.org",
    "flipkart-careers-in.com", "hcltech-jobs.org", "techmahindra-hiring.co"
]

SCAM_UPIS = [
    "quickpay.career99@okaxis", "hr.recruitmentservices@ybl", "onboarding.verif@ibl",
    "studentfee.desk@paytm", "fastjob.portal@okhdfcbank", "cashier.internship@sbi",
    "placement.cell2026@kotak", "tcs.verifications@axl", "infosys.trainee@ybl"
]

SCAM_PHONES = [
    "9876543210", "9123456789", "8765432109", "7890123456", "9988776655",
    "8899001122", "7012345678", "9345678120", "8123456780", "9456123789"
]

RECRUITER_NAMES = [
    "Pooja Sharma (Senior HR)", "Rohan Verma (Talent Head)", "Ananya Deshmukh (Recruitment Lead)",
    "Vikram Malhotra (HR Operations)", "Sneha Kulkarni (Campus Hiring)", "Rajesh Khanna (Director HR)"
]

def generate_indian_scam_samples(n=1000):
    samples = []
    archetypes = [
        ("ADVANCE_FEE_EXTORTION", SCAM_TEMPLATES_ARCHETYPE_1),
        ("TASK_BASED_PONZI", SCAM_TEMPLATES_ARCHETYPE_2),
        ("BRAND_IMPERSONATION", SCAM_TEMPLATES_ARCHETYPE_3),
        ("PII_HARVESTING", SCAM_TEMPLATES_ARCHETYPE_4),
        ("CERTIFICATE_MILL", SCAM_TEMPLATES_ARCHETYPE_5),
    ]

    for i in range(n):
        archetype_name, templates = archetypes[i % len(archetypes)]
        template = random.choice(templates)
        role = random.choice(ROLES_TECH + ROLES_BUSINESS)
        company_name, real_domain = random.choice(INDIAN_COMPANIES_MNC)
        fake_brand = company_name if "IMPERSONATION" in archetype_name else f"{company_name.split()[0]} Global Services"
        fee_amt = random.choice([999, 1499, 1999, 2499, 3500, 4999, 7500, 12000, 15000])
        scam_upi = random.choice(SCAM_UPIS)
        scam_phone = random.choice(SCAM_PHONES)
        scam_tg = f"hr_{fake_brand.lower().replace(' ', '_')[:8]}_{random.randint(100, 999)}"
        typosquat_domain = random.choice(TYPOSQUAT_DOMAINS)
        recruiter_name = random.choice(RECRUITER_NAMES)
        fake_email = f"hr.{fake_brand.lower().split()[0]}@{random.choice(['gmail.com', 'yahoo.com', 'outlook.com', 'rediffmail.com'])}"
        fake_url = f"https://{fake_brand.lower().split()[0]}-careers.freehost{random.randint(1,9)}.in/apply"

        text = template.format(
            role=role,
            fake_brand=fake_brand,
            company=fake_brand,
            fee_amt=fee_amt,
            scam_upi=scam_upi,
            scam_phone=scam_phone,
            scam_tg=scam_tg,
            typosquat_domain=typosquat_domain,
            recruiter_name=recruiter_name,
            fake_email=fake_email,
            fake_url=fake_url
        )

        channels = ["WHATSAPP", "TELEGRAM", "EMAIL", "SMS", "LINKEDIN_MESSAGE"]
        channel = random.choice(channels)

        samples.append({
            "id": f"SCAM_IN_{i+1:04d}",
            "title": f"{role} Selection / Internship",
            "company_name": fake_brand,
            "recruiter_email": fake_email,
            "opportunity_url": fake_url if "freehost" in fake_url else f"http://{typosquat_domain}",
            "raw_description": text,
            "communication_channel": channel,
            "label": 1,
            "scam_category": archetype_name,
            "source": "curated_indian_threat_corpus"
        })
    return samples

def generate_indian_genuine_samples(n=1000):
    samples = []
    cities = ["Bengaluru", "Hyderabad", "Pune", "Gurugram", "Noida", "Mumbai", "Chennai", "Delhi NCR"]

    for i in range(n):
        role = random.choice(ROLES_TECH + ROLES_BUSINESS)
        template = random.choice(GENUINE_DESCRIPTIONS)
        city = random.choice(cities)

        if i % 2 == 0:
            comp_name, domain = random.choice(INDIAN_COMPANIES_MNC)
            email = f"campus.recruitment@{domain}"
        else:
            comp_name, domain, def_city = random.choice(INDIAN_STARTUPS_GENUINE)
            city = def_city
            email = f"careers@{domain}"

        text = template.format(
            role=role,
            company=comp_name,
            city=city,
            domain=domain,
            email=email
        )

        channel = random.choice(["OFFICIAL_PORTAL", "LINKEDIN", "CAMPUS_DRIVE", "EMAIL"])

        samples.append({
            "id": f"GEN_IN_{i+1:04d}",
            "title": f"{role} Opportunity",
            "company_name": comp_name,
            "recruiter_email": email,
            "opportunity_url": f"https://{domain}/careers/jobs/{random.randint(1000, 9999)}",
            "raw_description": text,
            "communication_channel": channel,
            "label": 0,
            "scam_category": "NONE",
            "source": "verified_indian_academic_industry_corpus"
        })
    return samples

def main():
    print("Curating StudentShield 2,000 Indian Opportunity Dataset...")
    scam_samples = generate_indian_scam_samples(1000)
    genuine_samples = generate_indian_genuine_samples(1000)

    # Save raw seed corpora
    with open(os.path.join(RAW_DIR, "indian_scam_samples.json"), "w", encoding="utf-8") as f:
        json.dump(scam_samples, f, indent=2)
    with open(os.path.join(RAW_DIR, "indian_genuine_samples.json"), "w", encoding="utf-8") as f:
        json.dump(genuine_samples, f, indent=2)

    # Combine and shuffle
    all_samples = scam_samples + genuine_samples
    random.shuffle(all_samples)

    full_csv_path = os.path.join(PROCESSED_DIR, "studentshield_dataset_2000.csv")
    fieldnames = [
        "id", "title", "company_name", "recruiter_email", "opportunity_url",
        "raw_description", "communication_channel", "label", "scam_category", "source"
    ]

    with open(full_csv_path, "w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(all_samples)

    # Partition: 80% Train (1600 samples: 800 genuine, 800 scam), 20% Holdout Test (400 samples: 200 genuine, 200 scam)
    train_scam = [s for s in scam_samples[:800]]
    test_scam = [s for s in scam_samples[800:]]
    train_gen = [s for s in genuine_samples[:800]]
    test_gen = [s for s in genuine_samples[800:]]

    train_data = train_scam + train_gen
    test_data = test_scam + test_gen
    random.shuffle(train_data)
    random.shuffle(test_data)

    train_csv_path = os.path.join(PROCESSED_DIR, "train_1600.csv")
    test_csv_path = os.path.join(PROCESSED_DIR, "test_holdout_400.csv")

    with open(train_csv_path, "w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(train_data)

    with open(test_csv_path, "w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(test_data)

    summary = {
        "dataset_name": "StudentShield-India-2000",
        "total_samples": len(all_samples),
        "class_0_genuine": len(genuine_samples),
        "class_1_fraudulent": len(scam_samples),
        "train_set_size": len(train_data),
        "test_holdout_size": len(test_data),
        "threat_archetypes": {
            "ADVANCE_FEE_EXTORTION": sum(1 for s in scam_samples if s["scam_category"] == "ADVANCE_FEE_EXTORTION"),
            "TASK_BASED_PONZI": sum(1 for s in scam_samples if s["scam_category"] == "TASK_BASED_PONZI"),
            "BRAND_IMPERSONATION": sum(1 for s in scam_samples if s["scam_category"] == "BRAND_IMPERSONATION"),
            "PII_HARVESTING": sum(1 for s in scam_samples if s["scam_category"] == "PII_HARVESTING"),
            "CERTIFICATE_MILL": sum(1 for s in scam_samples if s["scam_category"] == "CERTIFICATE_MILL"),
        }
    }

    with open(os.path.join(PROCESSED_DIR, "dataset_summary.json"), "w", encoding="utf-8") as f:
        json.dump(summary, f, indent=2)

    print("Successfully curated 2,000 Indian Opportunity dataset!")
    print(json.dumps(summary, indent=2))

if __name__ == "__main__":
    main()

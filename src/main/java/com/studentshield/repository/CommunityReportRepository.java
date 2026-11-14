package com.studentshield.repository;

import com.studentshield.model.CommunityReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CommunityReportRepository extends JpaRepository<CommunityReport, UUID> {
    List<CommunityReport> findTop50ByOrderByCreatedAtDesc();
    List<CommunityReport> findByCompanyNameContainingIgnoreCase(String companyName);
    List<CommunityReport> findByScamCategoryIgnoreCase(String scamCategory);
}

package com.studentshield.repository;

import com.studentshield.model.OpportunityScan;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OpportunityScanRepository extends JpaRepository<OpportunityScan, UUID> {
    Optional<OpportunityScan> findByRawTextHash(String rawTextHash);
    List<OpportunityScan> findTop20ByOrderByCreatedAtDesc();
}

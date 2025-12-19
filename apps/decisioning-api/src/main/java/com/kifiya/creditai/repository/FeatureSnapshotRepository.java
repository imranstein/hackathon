package com.kifiya.creditai.repository;

import com.kifiya.creditai.entity.FeatureSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface FeatureSnapshotRepository extends JpaRepository<FeatureSnapshot, UUID> {
    Optional<FeatureSnapshot> findByDecisionId(UUID decisionId);
}

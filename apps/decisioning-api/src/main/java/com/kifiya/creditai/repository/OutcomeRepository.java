package com.kifiya.creditai.repository;

import com.kifiya.creditai.entity.Outcome;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OutcomeRepository extends JpaRepository<Outcome, UUID> {
    Optional<Outcome> findByDecisionId(UUID decisionId);
}

package com.kifiya.creditai.repository;

import com.kifiya.creditai.entity.Outcome;
import com.kifiya.creditai.entity.Outcome;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OutcomeRepository extends JpaRepository<Outcome, UUID> {
    Optional<Outcome> findByDecisionId(UUID decisionId);

    @Query("""
            SELECT o FROM Outcome o
            JOIN Decision d ON o.decisionId = d.decisionId
            WHERE d.customerRef = :customerRef
            ORDER BY o.observedAt DESC
            """)
    List<Outcome> findRecentByCustomerRef(String customerRef, Pageable pageable);
}

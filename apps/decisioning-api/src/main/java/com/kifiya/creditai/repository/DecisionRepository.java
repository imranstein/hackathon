package com.kifiya.creditai.repository;

import com.kifiya.creditai.entity.Decision;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DecisionRepository extends JpaRepository<Decision, UUID> {
    
    Optional<Decision> findByRequestId(String requestId);
    
    boolean existsByRequestId(String requestId);
    
    List<Decision> findByCustomerRef(String customerRef);
    
    Page<Decision> findByDecision(String decision, Pageable pageable);
    
    @Query("SELECT d FROM Decision d WHERE d.decision = 'REVIEW' ORDER BY d.createdAt DESC")
    List<Decision> findReviewQueue(Pageable pageable);
    
    Page<Decision> findByCustomerRefAndDecision(String customerRef, String decision, Pageable pageable);
    
    Page<Decision> findByTier(Integer tier, Pageable pageable);
}

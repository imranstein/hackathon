package com.kifiya.creditai.repository;

import com.kifiya.creditai.entity.AgentAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AgentActionRepository extends JpaRepository<AgentAction, UUID> {
    List<AgentAction> findByDecisionId(UUID decisionId);
    List<AgentAction> findByAgentId(String agentId);
}

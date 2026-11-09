package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.entity.AgentStepEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface AgentStepRepository extends JpaRepository<AgentStepEntity, UUID> {
    List<AgentStepEntity> findBySessionIdOrderBySeqAsc(UUID sessionId);

    long countBySessionId(UUID sessionId);

    Optional<AgentStepEntity> findFirstBySessionIdAndEvidenceRef(UUID sessionId, String evidenceRef);
}
package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentPlanEntity;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AgentPlanRepository extends JpaRepository<AgentPlanEntity, UUID> {

  Optional<AgentPlanEntity> findFirstBySessionIdAndStatusInOrderByVersionDesc(
      UUID sessionId, Collection<String> statuses);

  List<AgentPlanEntity> findBySessionIdOrderByVersionAsc(UUID sessionId);

  Optional<AgentPlanEntity> findFirstBySessionIdOrderByVersionDesc(UUID sessionId);
}

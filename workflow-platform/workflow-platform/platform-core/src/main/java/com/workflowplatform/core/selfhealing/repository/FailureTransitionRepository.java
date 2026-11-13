package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureTransitionEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FailureTransitionRepository extends JpaRepository<FailureTransitionEntity, UUID> {

  List<FailureTransitionEntity> findByFailureIdOrderByOccurredAtAsc(UUID failureId);
}

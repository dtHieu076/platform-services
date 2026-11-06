package com.workflowplatform.core.selfhealing.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

import com.workflowplatform.core.selfhealing.domain.entity.FailureTransitionEntity;

public interface FailureTransitionRepository extends JpaRepository<FailureTransitionEntity, UUID> {

  List<FailureTransitionEntity> findByFailureIdOrderByOccurredAtAsc(UUID failureId);
}

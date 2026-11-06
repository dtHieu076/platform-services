package com.workflowplatform.core.selfhealing.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

import com.workflowplatform.core.selfhealing.domain.entity.FailureFindingEntity;

public interface FailureFindingRepository extends JpaRepository<FailureFindingEntity, UUID> {

  List<FailureFindingEntity> findByFailureIdOrderByCreatedAtAsc(UUID failureId);

  void deleteByFailureId(UUID failureId);
}

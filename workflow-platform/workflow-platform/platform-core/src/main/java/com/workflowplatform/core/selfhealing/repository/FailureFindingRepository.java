package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureFindingEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FailureFindingRepository extends JpaRepository<FailureFindingEntity, UUID> {

  List<FailureFindingEntity> findByFailureIdOrderByCreatedAtAsc(UUID failureId);

  void deleteByFailureId(UUID failureId);
}

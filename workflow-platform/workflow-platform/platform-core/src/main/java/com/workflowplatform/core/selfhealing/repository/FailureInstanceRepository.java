package com.workflowplatform.core.selfhealing.repository;

import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureInstanceEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FailureInstanceRepository extends JpaRepository<FailureInstanceEntity, UUID> {

  List<FailureInstanceEntity> findByFailureIdOrderByDetectedAtAsc(UUID failureId);

  Optional<FailureInstanceEntity> findByFailureIdAndProcessInstanceId(
      UUID failureId, UUID processInstanceId);
}

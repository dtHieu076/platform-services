package com.workflowplatform.core.selfhealing.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

import com.workflowplatform.core.selfhealing.domain.entity.FailureInstanceEntity;

public interface FailureInstanceRepository extends JpaRepository<FailureInstanceEntity, UUID> {

  List<FailureInstanceEntity> findByFailureIdOrderByDetectedAtAsc(UUID failureId);

  Optional<FailureInstanceEntity> findByFailureIdAndProcessInstanceId(
      UUID failureId, UUID processInstanceId);
}

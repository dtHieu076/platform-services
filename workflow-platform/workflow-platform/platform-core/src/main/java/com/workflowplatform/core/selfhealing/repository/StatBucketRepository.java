package com.workflowplatform.core.selfhealing.repository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

import com.workflowplatform.core.selfhealing.domain.entity.StatBucketEntity;

public interface StatBucketRepository extends JpaRepository<StatBucketEntity, UUID> {

  Optional<StatBucketEntity>
      findByProcessDefinitionIdAndElementIdAndJobTypeAndBucketStartAndBucketDurationMinutes(
          UUID processDefinitionId,
          String elementId,
          String jobType,
          Instant bucketStart,
          int bucketDurationMinutes);

  Optional<StatBucketEntity>
      findTopByProcessDefinitionIdAndElementIdAndJobTypeOrderByBucketStartDesc(
          UUID processDefinitionId, String elementId, String jobType);

  long countByProcessDefinitionIdAndElementIdAndJobType(
      UUID processDefinitionId, String elementId, String jobType);
}

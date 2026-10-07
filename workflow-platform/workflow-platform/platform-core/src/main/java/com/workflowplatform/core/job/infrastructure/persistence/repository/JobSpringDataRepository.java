package com.workflowplatform.core.job.infrastructure.persistence.repository;

import com.workflowplatform.core.job.infrastructure.persistence.entity.JobJpaEntity;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface JobSpringDataRepository
    extends JpaRepository<JobJpaEntity, UUID>, JpaSpecificationExecutor<JobJpaEntity> {

  List<JobJpaEntity> findByEnvironmentIdAndIdIn(UUID environmentId, Collection<UUID> ids);

  @Query(
      "select j from JobJpaEntity j where j.processInstanceId = :instanceId and j.status in"
          + " :statuses")
  List<JobJpaEntity> findByProcessInstanceIdAndStatusIn(
      @Param("instanceId") UUID instanceId, @Param("statuses") Collection<String> statuses);

  Optional<JobJpaEntity> findByZeebeJobKey(Long zeebeJobKey);
}

package com.workflowplatform.core.job.infrastructure.persistence.repository;

import com.workflowplatform.core.job.infrastructure.persistence.entity.JobJpaEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface JobSpringDataRepository extends JpaRepository<JobJpaEntity, UUID>, JpaSpecificationExecutor<JobJpaEntity> {
    List<JobJpaEntity> findByEnvironmentIdAndIdIn(UUID environmentId, Collection<UUID> ids);
}

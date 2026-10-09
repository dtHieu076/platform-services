package com.workflowplatform.core.integration.infrastructure.persistence.repository;

import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ServiceSpringDataRepository
    extends JpaRepository<ServiceJpaEntity, UUID>, JpaSpecificationExecutor<ServiceJpaEntity> {

  boolean existsByEnvironmentIdAndNameAndDeletedAtIsNull(UUID environmentId, String name);

  Optional<ServiceJpaEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);
}

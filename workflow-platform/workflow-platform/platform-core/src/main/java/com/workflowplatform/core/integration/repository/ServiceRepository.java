package com.workflowplatform.core.integration.repository;

import com.workflowplatform.core.integration.entity.ServiceEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ServiceRepository
    extends JpaRepository<ServiceEntity, UUID>, JpaSpecificationExecutor<ServiceEntity> {

  boolean existsByEnvironmentIdAndNameAndDeletedAtIsNull(UUID environmentId, String name);

  Optional<ServiceEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId);

  Optional<ServiceEntity> findByEnvironmentIdAndNameAndDeletedAtIsNull(
      UUID environmentId, String name);
}

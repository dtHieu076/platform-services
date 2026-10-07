package com.workflowplatform.core.integration.infrastructure.persistence.repository;

import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceProcessPermissionJpaEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceProcessPermissionSpringDataRepository
    extends JpaRepository<ServiceProcessPermissionJpaEntity, UUID> {
  List<ServiceProcessPermissionJpaEntity> findByServiceId(UUID serviceId);

  void deleteByServiceId(UUID serviceId);

  boolean existsByServiceIdAndProcessDefinitionId(UUID serviceId, UUID processDefinitionId);
}

package com.workflowplatform.core.integration.repository;

import com.workflowplatform.core.integration.entity.ServiceProcessPermissionEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceProcessPermissionRepository
    extends JpaRepository<ServiceProcessPermissionEntity, UUID> {

  List<ServiceProcessPermissionEntity> findByServiceId(UUID serviceId);

  void deleteByServiceId(UUID serviceId);

  boolean existsByServiceIdAndProcessDefinitionId(UUID serviceId, UUID processDefinitionId);
}

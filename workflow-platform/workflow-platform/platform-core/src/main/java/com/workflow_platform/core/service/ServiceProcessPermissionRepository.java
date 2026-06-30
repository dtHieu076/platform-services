package com.workflow_platform.core.service;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ServiceProcessPermissionRepository extends JpaRepository<ServiceProcessPermissionEntity, UUID> {
    Optional<ServiceProcessPermissionEntity> findByServiceIdAndProcessDefinitionIdAndRevokedAtIsNull(UUID serviceId, UUID processDefinitionId);
}

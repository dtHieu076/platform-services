package com.workflowplatform.core.integration;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/** Repository for service_process_permissions (explicit per-process start authorization for services). */
public interface ServiceProcessPermissionRepository extends JpaRepository<ServiceProcessPermissionEntity, UUID> {

    List<ServiceProcessPermissionEntity> findByServiceIdAndRevokedAtIsNull(UUID serviceId);
}

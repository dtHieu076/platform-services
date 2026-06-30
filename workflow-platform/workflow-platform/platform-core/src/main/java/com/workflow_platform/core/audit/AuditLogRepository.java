package com.workflow_platform.core.audit;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLogEntity, UUID> {
    List<AuditLogEntity> findByActorUserId(UUID actorUserId);
    List<AuditLogEntity> findByResourceTypeAndResourceId(String resourceType, String resourceId);
    List<AuditLogEntity> findByActionAndEnvironmentId(String action, UUID environmentId);
}

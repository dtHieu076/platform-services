package com.workflowplatform.core.auditlog.application.result;

import java.time.Instant;
import java.util.UUID;

public record AuditLogView(
        UUID id,
        String actorType,
        UUID actorUserId,
        UUID actorServiceId,
        String actorName,
        String action,
        String resourceType,
        String resourceId,
        String resourceName,
        String ipAddress,
        Instant createdAt) {
}

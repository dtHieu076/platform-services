package com.workflowplatform.core.auditlog.application.result;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditLogDetailView(
    UUID id,
    UUID environmentId,
    String actorType,
    UUID actorUserId,
    UUID actorServiceId,
    String actorName,
    String action,
    String resourceType,
    String resourceId,
    String resourceName,
    Map<String, Object> beforeState,
    Map<String, Object> afterState,
    String reason,
    String ipAddress,
    String userAgent,
    String requestId,
    Instant createdAt) {}

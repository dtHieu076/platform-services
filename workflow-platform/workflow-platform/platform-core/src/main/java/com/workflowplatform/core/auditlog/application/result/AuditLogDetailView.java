package com.workflowplatform.core.auditlog.application.result;

import java.time.Instant;
import java.util.UUID;

/**
 * View Model biểu diễn thông tin chi tiết một bản ghi kiểm toán phục vụ tra cứu trên AdminUI.
 */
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
        String beforeState,
        String afterState,
        String reason,
        String ipAddress,
        String userAgent,
        String requestId,
        Instant createdAt) {
}
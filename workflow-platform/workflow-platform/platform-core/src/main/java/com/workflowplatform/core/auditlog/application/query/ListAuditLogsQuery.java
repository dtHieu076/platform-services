package com.workflowplatform.core.auditlog.application.query;

import java.time.Instant;
import java.util.UUID;

public record ListAuditLogsQuery(
        UUID environmentId,
        int page,
        int pageSize,
        UUID actorUserId,
        String action,
        String resourceType,
        Instant createdAfter,
        Instant createdBefore) {
    public int safePage() { return Math.max(1, page); }
    public int safePageSize() { return Math.max(1, Math.min(pageSize, 100)); }
}

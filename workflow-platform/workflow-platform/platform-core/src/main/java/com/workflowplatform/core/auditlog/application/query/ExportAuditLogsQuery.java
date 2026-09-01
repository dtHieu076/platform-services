package com.workflowplatform.core.auditlog.application.query;

import java.time.Instant;
import java.util.UUID;

public record ExportAuditLogsQuery(
        UUID environmentId,
        UUID actorUserId,
        String action,
        String resourceType,
        Instant createdAfter,
        Instant createdBefore,
        int limit) {
    public int safeLimit() { return limit <= 0 ? 100000 : Math.min(limit, 100000); }
}

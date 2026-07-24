package com.workflowplatform.core.auditlog;

import com.workflowplatform.core.auditlog.dto.AuditLogResponse;
import com.workflowplatform.core.common.response.PageResponse;

import java.time.Instant;
import java.util.UUID;

/**
 * Service contract for Audit Log queries (UC-51).
 * Implementation reads exclusively from the append-only "audit_logs" table.
 */
public interface AuditLogService {

    // UC-51: query audit log entries with filters
    PageResponse<AuditLogResponse> list(String environment, Integer page, Integer pageSize, UUID actorUserId,
            String action, String resourceType, Instant createdAfter,
            Instant createdBefore);
}

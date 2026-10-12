package com.workflowplatform.core.auditlog.dto.request;

import java.time.Instant;
import java.util.UUID;

public record ExportAuditLogsRequest(
    UUID actorUserId,
    String action,
    String resourceType,
    Instant createdAfter,
    Instant createdBefore) {}

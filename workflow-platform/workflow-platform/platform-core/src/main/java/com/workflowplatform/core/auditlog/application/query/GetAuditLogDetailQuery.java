package com.workflowplatform.core.auditlog.application.query;

import java.util.UUID;

public record GetAuditLogDetailQuery(UUID environmentId, UUID auditLogId) {
}

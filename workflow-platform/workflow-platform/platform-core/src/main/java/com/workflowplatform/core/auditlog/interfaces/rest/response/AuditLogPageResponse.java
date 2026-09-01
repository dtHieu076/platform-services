package com.workflowplatform.core.auditlog.interfaces.rest.response;

import java.util.List;

public record AuditLogPageResponse(List<AuditLogResponse> items, long totalItems, int page, int pageSize) {
}

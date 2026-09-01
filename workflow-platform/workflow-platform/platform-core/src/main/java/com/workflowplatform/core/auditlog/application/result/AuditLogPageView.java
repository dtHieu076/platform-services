package com.workflowplatform.core.auditlog.application.result;

import java.util.List;

public record AuditLogPageView(List<AuditLogView> items, long totalItems, int page, int pageSize) {
}

package com.workflowplatform.core.auditlog.dto.response;

import java.util.List;

public record AuditLogPageResponse(
    List<AuditLogResponse> items, long totalItems, int page, int pageSize) {

  public AuditLogPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

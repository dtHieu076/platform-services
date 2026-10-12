package com.workflowplatform.core.auditlog.dto.request;

import java.time.Instant;
import java.util.UUID;

public record ListAuditLogsRequest(
    Integer page,
    Integer pageSize,
    UUID actorUserId,
    String action,
    String resourceType,
    Instant createdAfter,
    Instant createdBefore,
    String resourceId) {

  public static final int DEFAULT_PAGE = 1;
  public static final int DEFAULT_PAGE_SIZE = 20;

  public int safePage() {
    return page == null || page < 1 ? DEFAULT_PAGE : page;
  }

  public int safePageSize() {
    return pageSize == null || pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, 100);
  }
}

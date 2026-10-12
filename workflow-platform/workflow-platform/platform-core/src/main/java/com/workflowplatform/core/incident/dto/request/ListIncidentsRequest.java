package com.workflowplatform.core.incident.dto.request;

import java.time.Instant;
import java.util.UUID;

public record ListIncidentsRequest(
    Integer page,
    Integer pageSize,
    String status,
    UUID processDefinitionId,
    UUID topicId,
    String incidentType,
    Instant createdAfter,
    Instant createdBefore,
    String sortBy,
    String sortDir,
    UUID lockedByServiceId) {

  public static final int DEFAULT_PAGE = 1;
  public static final int DEFAULT_PAGE_SIZE = 20;
  public static final String DEFAULT_SORT_BY = "createdAt";
  public static final String DEFAULT_SORT_DIR = "desc";

  public int safePage() {
    return page == null || page < 1 ? DEFAULT_PAGE : page;
  }

  public int safePageSize() {
    return pageSize == null || pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, 100);
  }

  public String safeSortBy() {
    return sortBy == null || sortBy.isBlank() ? DEFAULT_SORT_BY : sortBy;
  }

  public String safeSortDir() {
    return sortDir == null || sortDir.isBlank() ? DEFAULT_SORT_DIR : sortDir;
  }
}

package com.workflowplatform.core.job.dto.request;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ListJobsRequest(
    Integer page,
    Integer pageSize,
    List<String> statuses,
    UUID topicId,
    String topicName,
    UUID processDefinitionId,
    UUID processInstanceId,
    UUID lockedByServiceId,
    Instant createdAfter,
    Instant createdBefore,
    String sortBy,
    String sortDir) {

  public static final int DEFAULT_PAGE = 1;
  public static final int DEFAULT_PAGE_SIZE = 20;
  public static final String DEFAULT_SORT_BY = "createdAt";
  public static final String DEFAULT_SORT_DIR = "desc";

  public ListJobsRequest {
    statuses = statuses == null ? List.of() : List.copyOf(statuses);
  }

  public int rawPage() {
    return page == null ? DEFAULT_PAGE : page;
  }

  public int rawPageSize() {
    return pageSize == null ? DEFAULT_PAGE_SIZE : pageSize;
  }

  public String rawSortBy() {
    return sortBy == null || sortBy.isBlank() ? DEFAULT_SORT_BY : sortBy;
  }

  public String rawSortDir() {
    return sortDir == null || sortDir.isBlank() ? DEFAULT_SORT_DIR : sortDir;
  }
}

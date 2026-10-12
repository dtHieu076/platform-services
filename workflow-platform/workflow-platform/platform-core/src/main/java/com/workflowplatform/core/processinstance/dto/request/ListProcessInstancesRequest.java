package com.workflowplatform.core.processinstance.dto.request;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ListProcessInstancesRequest(
    Integer page,
    Integer pageSize,
    List<String> status,
    UUID processDefinitionId,
    String processKey,
    String businessKey,
    UUID startedByServiceId,
    Instant startedAfter,
    Instant startedBefore,
    Boolean hasIncident,
    String sortBy,
    String sortDir) {

  public static final int DEFAULT_PAGE = 1;
  public static final int DEFAULT_PAGE_SIZE = 20;
  public static final String DEFAULT_SORT_BY = "startTime";
  public static final String DEFAULT_SORT_DIR = "desc";

  public ListProcessInstancesRequest {
    status = status == null ? List.of() : List.copyOf(status);
  }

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

package com.workflowplatform.core.usertask.dto.request;

import java.time.Instant;
import java.util.UUID;

public record ListUserTasksRequest(
    Integer page,
    Integer pageSize,
    String state,
    String assignee,
    UUID processInstanceId,
    String bpmnProcessId,
    String bpmnElementId,
    Instant dueBefore,
    String sortBy,
    String sortDir) {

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

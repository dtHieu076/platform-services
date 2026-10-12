package com.workflowplatform.core.processdefinition.dto.request;

import java.util.List;
import java.util.UUID;

public record ListProcessDefinitionsRequest(
    Integer page,
    Integer pageSize,
    String search,
    String status,
    UUID ownerTeamId,
    List<String> tags,
    String sortBy,
    String sortDir) {

  public static final int DEFAULT_PAGE = 1;
  public static final int DEFAULT_PAGE_SIZE = 20;
  public static final String DEFAULT_SORT_BY = "createdAt";
  public static final String DEFAULT_SORT_DIR = "desc";

  public ListProcessDefinitionsRequest {
    tags = tags == null ? List.of() : List.copyOf(tags);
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

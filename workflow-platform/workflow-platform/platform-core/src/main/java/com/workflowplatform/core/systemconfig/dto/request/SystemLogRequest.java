package com.workflowplatform.core.systemconfig.dto.request;

import java.time.Instant;

public record SystemLogRequest(
    Integer page,
    Integer pageSize,
    String level,
    String module,
    String search,
    Instant from,
    Instant to) {

  public static final int DEFAULT_PAGE = 1;
  public static final int DEFAULT_PAGE_SIZE = 20;

  public int safePage() {
    return page == null || page < 1 ? DEFAULT_PAGE : page;
  }

  public int safePageSize() {
    return pageSize == null || pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, 100);
  }
}

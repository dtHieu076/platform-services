package com.workflowplatform.core.identityaccess.user.dto.request;

import java.util.UUID;

public record ListUsersRequest(
    Integer page, Integer pageSize, String search, UUID teamId, String status, String role) {

  public static final int DEFAULT_PAGE = 1;
  public static final int DEFAULT_PAGE_SIZE = 20;

  public int safePage() {
    return page == null || page < 1 ? DEFAULT_PAGE : page;
  }

  public int safePageSize() {
    return pageSize == null || pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, 100);
  }
}

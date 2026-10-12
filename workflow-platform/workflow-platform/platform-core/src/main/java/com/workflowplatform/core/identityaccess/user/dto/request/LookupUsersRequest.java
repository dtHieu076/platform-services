package com.workflowplatform.core.identityaccess.user.dto.request;

public record LookupUsersRequest(String search, Integer limit) {
  public int safeLimit() {
    return limit == null || limit <= 0 ? 20 : Math.min(limit, 50);
  }
}

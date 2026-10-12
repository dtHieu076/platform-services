package com.workflowplatform.core.processdefinition.dto.request;

public record ListTagsMasterRequest(String search, Integer limit) {

  public int safeLimit() {
    return limit == null || limit <= 0 ? 20 : Math.min(limit, 50);
  }
}

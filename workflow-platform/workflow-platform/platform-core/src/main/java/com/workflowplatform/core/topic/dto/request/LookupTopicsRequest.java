package com.workflowplatform.core.topic.dto.request;

public record LookupTopicsRequest(String keyword, Integer limit) {

  public int safeLimit() {
    return limit == null || limit <= 0 ? 20 : Math.min(limit, 50);
  }
}

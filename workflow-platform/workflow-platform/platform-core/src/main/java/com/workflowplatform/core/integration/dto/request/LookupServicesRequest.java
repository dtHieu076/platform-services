package com.workflowplatform.core.integration.dto.request;

public record LookupServicesRequest(String search, Integer limit) {

  public int safeLimit() {
    return limit == null || limit <= 0 ? 20 : Math.min(limit, 50);
  }
}

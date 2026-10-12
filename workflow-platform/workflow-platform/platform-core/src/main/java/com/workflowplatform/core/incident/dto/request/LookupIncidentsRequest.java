package com.workflowplatform.core.incident.dto.request;

public record LookupIncidentsRequest(String search, Integer limit) {

  public int safeLimit() {
    return limit == null || limit <= 0 ? 20 : Math.min(limit, 50);
  }
}

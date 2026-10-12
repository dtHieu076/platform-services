package com.workflowplatform.core.integration.dto.request;

public record ListRecentFailuresRequest(Integer hours, Integer limit) {

  private static final int DEFAULT_HOURS = 24;
  private static final int MAX_HOURS = 24 * 30;
  private static final int DEFAULT_LIMIT = 20;
  private static final int MAX_LIMIT = 100;

  public int safeHours() {
    return hours == null || hours <= 0 ? DEFAULT_HOURS : Math.min(hours, MAX_HOURS);
  }

  public int safeLimit() {
    return limit == null || limit <= 0 ? DEFAULT_LIMIT : Math.min(limit, MAX_LIMIT);
  }
}

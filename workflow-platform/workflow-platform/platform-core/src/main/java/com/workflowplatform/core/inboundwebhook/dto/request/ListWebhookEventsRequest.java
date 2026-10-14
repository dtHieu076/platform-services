package com.workflowplatform.core.inboundwebhook.dto.request;

import java.time.Instant;

public record ListWebhookEventsRequest(
    Integer page, Integer pageSize, String status, Instant receivedAfter, Instant receivedBefore) {

  public static final int DEFAULT_PAGE = 1;
  public static final int DEFAULT_PAGE_SIZE = 20;

  public int safePage() {
    return page == null || page < 1 ? DEFAULT_PAGE : page;
  }

  public int safePageSize() {
    return pageSize == null || pageSize <= 0 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, 200);
  }
}

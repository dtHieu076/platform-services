package com.workflowplatform.core.inboundwebhook.dto.response;

import java.util.List;

public record WebhookEventPageResponse(
    List<WebhookEventResponse> items, long totalItems, int page, int pageSize) {

  public WebhookEventPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

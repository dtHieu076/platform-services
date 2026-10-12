package com.workflowplatform.core.notification.dto.response;

import java.util.List;

public record WebhookSubscriptionPageResponse(
    List<WebhookSubscriptionResponse> items, long totalItems, int page, int pageSize) {

  public WebhookSubscriptionPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

package com.workflowplatform.core.notification.dto.response;

import java.util.List;

public record WebhookDeliveryLogPageResponse(
    List<WebhookDeliveryLogResponse> items, long totalItems, int page, int pageSize) {

  public WebhookDeliveryLogPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

package com.workflowplatform.core.inboundwebhook.dto.response;

import java.util.List;

public record WebhookEndpointPageResponse(
    List<WebhookEndpointResponse> items, long totalItems, int page, int pageSize) {

  public WebhookEndpointPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

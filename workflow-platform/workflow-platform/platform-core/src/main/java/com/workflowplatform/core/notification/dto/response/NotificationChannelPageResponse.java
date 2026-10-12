package com.workflowplatform.core.notification.dto.response;

import java.util.List;

public record NotificationChannelPageResponse(
    List<NotificationChannelResponse> items, long totalItems, int page, int pageSize) {

  public NotificationChannelPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

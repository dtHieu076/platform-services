package com.workflowplatform.core.backgroundjob.dto.response;

import java.util.List;

public record BackgroundJobPageResponse(
    List<BackgroundJobDetailsResponse> items, long totalItems, int page, int pageSize) {

  public BackgroundJobPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

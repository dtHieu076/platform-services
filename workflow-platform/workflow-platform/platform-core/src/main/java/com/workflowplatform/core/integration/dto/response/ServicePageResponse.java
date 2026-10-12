package com.workflowplatform.core.integration.dto.response;

import java.util.List;

public record ServicePageResponse(
    List<ServiceListItemResponse> items, long totalItems, int page, int pageSize) {

  public ServicePageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

package com.workflowplatform.core.incident.dto.response;

import java.util.List;

public record IncidentPageResponse(
    List<IncidentListItemResponse> items, long totalItems, int page, int pageSize) {

  public IncidentPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

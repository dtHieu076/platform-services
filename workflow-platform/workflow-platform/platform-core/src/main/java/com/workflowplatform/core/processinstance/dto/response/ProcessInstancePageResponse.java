package com.workflowplatform.core.processinstance.dto.response;

import java.util.List;

public record ProcessInstancePageResponse(
    List<ProcessInstanceListItemResponse> items, long totalItems, int page, int pageSize) {

  public ProcessInstancePageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

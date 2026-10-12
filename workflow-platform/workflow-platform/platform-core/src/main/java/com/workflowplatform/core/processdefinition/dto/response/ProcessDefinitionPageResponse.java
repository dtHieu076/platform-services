package com.workflowplatform.core.processdefinition.dto.response;

import java.util.List;

public record ProcessDefinitionPageResponse(
    List<ProcessDefinitionResponse> items, long totalItems, int page, int pageSize) {

  public ProcessDefinitionPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

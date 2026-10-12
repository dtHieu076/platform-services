package com.workflowplatform.core.systemconfig.dto.response;

import java.util.List;
import java.util.Map;

public record SystemLogPageResponse(
    List<Map<String, Object>> items, int page, int pageSize, long totalItems) {

  public SystemLogPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

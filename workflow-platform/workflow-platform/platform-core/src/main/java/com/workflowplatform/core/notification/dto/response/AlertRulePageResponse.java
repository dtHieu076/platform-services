package com.workflowplatform.core.notification.dto.response;

import java.util.List;

public record AlertRulePageResponse(
    List<AlertRuleResponse> items, long totalItems, int page, int pageSize) {

  public AlertRulePageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

package com.workflowplatform.core.identityaccess.user.dto.response;

import java.util.List;

public record UserActivityHistoryResponse(
    List<String> items, long totalItems, int page, int pageSize) {
  public UserActivityHistoryResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

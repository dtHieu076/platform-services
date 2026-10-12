package com.workflowplatform.core.usertask.dto.response;

import java.util.List;

public record UserTaskPageResponse(
    List<UserTaskListItemResponse> items, long totalItems, int page, int pageSize) {

  public UserTaskPageResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

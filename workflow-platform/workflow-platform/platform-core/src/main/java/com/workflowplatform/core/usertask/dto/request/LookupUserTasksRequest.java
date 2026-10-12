package com.workflowplatform.core.usertask.dto.request;

import java.util.UUID;

public record LookupUserTasksRequest(
    UUID processInstanceId, String assignee, String state, Integer limit) {

  public int safeLimit() {
    return limit == null || limit <= 0 ? 20 : Math.min(limit, 50);
  }
}

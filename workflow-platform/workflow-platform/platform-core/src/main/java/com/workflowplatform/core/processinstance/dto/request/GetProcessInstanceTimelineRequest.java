package com.workflowplatform.core.processinstance.dto.request;

import java.time.Instant;
import java.util.List;

public record GetProcessInstanceTimelineRequest(
    Instant from, Instant to, List<String> eventTypes, Integer page, Integer pageSize) {

  public GetProcessInstanceTimelineRequest {
    eventTypes = eventTypes == null ? List.of() : List.copyOf(eventTypes);
  }

  public int safePage() {
    return page == null || page < 1 ? 1 : page;
  }

  public int safePageSize() {
    if (pageSize == null || pageSize <= 0) {
      return 50;
    }
    return Math.min(pageSize, 200);
  }
}

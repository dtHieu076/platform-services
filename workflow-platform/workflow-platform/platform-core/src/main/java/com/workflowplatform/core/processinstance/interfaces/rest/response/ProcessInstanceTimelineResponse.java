package com.workflowplatform.core.processinstance.interfaces.rest.response;

import java.util.List;
import java.util.UUID;

public record ProcessInstanceTimelineResponse(
    UUID instanceId, List<TimelineEventResponse> items, long totalItems, int page, int pageSize) {

  public ProcessInstanceTimelineResponse {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

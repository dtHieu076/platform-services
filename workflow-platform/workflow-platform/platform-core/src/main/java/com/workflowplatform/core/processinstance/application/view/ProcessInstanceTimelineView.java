package com.workflowplatform.core.processinstance.application.view;

import java.util.List;
import java.util.UUID;

public record ProcessInstanceTimelineView(
    UUID instanceId, List<TimelineEventView> items, long totalItems, int page, int pageSize) {

  public ProcessInstanceTimelineView {
    items = items == null ? List.of() : List.copyOf(items);
  }
}

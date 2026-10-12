package com.workflowplatform.core.processinstance.dto.request;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BulkTerminatePreviewRequest(
    List<String> statuses,
    UUID processDefinitionId,
    String processKey,
    String businessKey,
    UUID startedByServiceId,
    Instant startedAfter,
    Instant startedBefore,
    Boolean hasIncident) {

  public BulkTerminatePreviewRequest {
    statuses = statuses == null ? List.of() : List.copyOf(statuses);
  }
}

package com.workflowplatform.core.processinstance.dto.request;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BulkTerminateRequest(
    List<String> statuses,
    UUID processDefinitionId,
    String processKey,
    String businessKey,
    UUID startedByServiceId,
    Instant startedAfter,
    Instant startedBefore,
    Boolean hasIncident,
    String reason,
    Boolean confirm,
    Boolean notifyActiveWorkers) {

  public BulkTerminateRequest {
    statuses = statuses == null ? List.of() : List.copyOf(statuses);
  }
}

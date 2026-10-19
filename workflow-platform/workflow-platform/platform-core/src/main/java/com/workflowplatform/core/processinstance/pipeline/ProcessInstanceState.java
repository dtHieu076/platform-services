package com.workflowplatform.core.processinstance.pipeline;

import java.time.Instant;
import java.util.UUID;

import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;

/** State bất biến của một process instance trong RocksDB. */
public record ProcessInstanceState(
    long zeebeProcessInstanceKey,
    UUID id,
    UUID environmentId,
    UUID processDefinitionId,
    Integer processVersion,
    String processKey,
    String businessKey,
    String status,
    Instant startTime,
    Instant endTime,
    Instant updatedAt,
    long lastPosition) {

  public static ProcessInstanceState initial(
      long zeebeKey, UUID envId, UUID defId, Integer version, String processKey, Instant at) {
    return new ProcessInstanceState(
        zeebeKey,
        ProcessInstanceEntity.deterministicId(zeebeKey),
        envId,
        defId,
        version,
        processKey,
        null,
        "running",
        at,
        null,
        at,
        0L);
  }

  public ProcessInstanceState withStatus(String newStatus, Instant at, long pos) {
    return new ProcessInstanceState(
        zeebeProcessInstanceKey,
        id,
        environmentId,
        processDefinitionId,
        processVersion,
        processKey,
        businessKey,
        newStatus,
        startTime,
        at,
        at,
        pos);
  }

  public ProcessInstanceState withBusinessKey(String bk) {
    return new ProcessInstanceState(
        zeebeProcessInstanceKey,
        id,
        environmentId,
        processDefinitionId,
        processVersion,
        processKey,
        bk,
        status,
        startTime,
        endTime,
        Instant.now(),
        lastPosition);
  }
}

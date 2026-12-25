package com.workflowplatform.core.processinstance.pipeline;

import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import java.time.Instant;
import java.util.UUID;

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

  public static ProcessInstanceState fromProjection(
      ProcessInstanceEntity entity, long lastPosition, Instant fallbackTime) {

    Instant updated = entity.getUpdatedAt() != null ? entity.getUpdatedAt() : fallbackTime;

    // Instance placeholder đã có bản ghi Zeebe tương ứng thì xem là running.
    String currentStatus = entity.isPlaceholder() ? "running" : entity.getStatus();

    return new ProcessInstanceState(
        entity.getZeebeProcessInstanceKey(),
        entity.getId(),
        entity.getEnvironmentId(),
        entity.getProcessDefinitionId(),
        entity.getProcessVersion(),
        entity.getProcessKey(),
        entity.getBusinessKey(),
        currentStatus,
        entity.getStartTime(),
        entity.getEndTime(),
        updated,
        lastPosition);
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

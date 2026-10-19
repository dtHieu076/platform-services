package com.workflowplatform.core.usertask.pipeline;

import java.time.Instant;
import java.util.UUID;

public record UserTaskState(
    long zeebeUserTaskKey,
    UUID id,
    UUID environmentId,
    UUID processInstanceId,
    long processInstanceKey,
    Long elementInstanceKey,
    String elementId,
    String bpmnProcessId,
    String state,
    String assignee,
    String formKey,
    Integer priority,
    Instant createdAt,
    Instant claimedAt,
    Instant completedAt,
    long lastPosition) {

  public static UserTaskState initial(long key, UUID env, UUID piId, long piKey, long pos) {
    return new UserTaskState(
        key,
        UUID.randomUUID(),
        env,
        piId,
        piKey,
        null,
        null,
        null,
        "created",
        null,
        null,
        null,
        Instant.now(),
        null,
        null,
        pos);
  }
}

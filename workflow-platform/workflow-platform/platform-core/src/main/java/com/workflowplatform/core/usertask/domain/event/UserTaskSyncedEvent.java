package com.workflowplatform.core.usertask.domain.event;

import java.time.Instant;
import java.util.UUID;

public record UserTaskSyncedEvent(UUID userTaskId, Long zeebeUserTaskKey, Instant occurredAt) {
}

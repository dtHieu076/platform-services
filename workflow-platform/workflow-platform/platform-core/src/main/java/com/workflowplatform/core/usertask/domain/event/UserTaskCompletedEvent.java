package com.workflowplatform.core.usertask.domain.event;

import java.time.Instant;
import java.util.UUID;

public record UserTaskCompletedEvent(UUID userTaskId, String action, UUID actorId, Instant occurredAt) {
}

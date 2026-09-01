package com.workflowplatform.core.usertask.domain.event;

import java.time.Instant;
import java.util.UUID;

public record UserTaskAssignedEvent(UUID userTaskId, String assignee, UUID actorId, Instant occurredAt) {
}

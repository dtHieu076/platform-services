package com.workflowplatform.core.selfhealing.dto.response;

import java.time.Instant;

public record FailureTransitionResponse(
    String id,
    String fromStatus,
    String toStatus,
    String reason,
    String actorType,
    String actorId,
    String actorName,
    Instant occurredAt) {}

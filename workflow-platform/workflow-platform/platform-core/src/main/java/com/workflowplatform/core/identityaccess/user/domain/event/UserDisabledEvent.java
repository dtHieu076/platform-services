package com.workflowplatform.core.identityaccess.user.domain.event;

public record UserDisabledEvent(java.util.UUID userId, java.util.UUID actorId, java.time.Instant occurredAt) {}

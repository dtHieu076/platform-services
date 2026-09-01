package com.workflowplatform.core.identityaccess.user.domain.event;

public record UserProfileUpdatedEvent(java.util.UUID userId, String displayName, java.time.Instant occurredAt) {}

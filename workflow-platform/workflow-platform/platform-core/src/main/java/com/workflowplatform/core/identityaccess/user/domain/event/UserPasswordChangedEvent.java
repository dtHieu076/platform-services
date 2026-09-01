package com.workflowplatform.core.identityaccess.user.domain.event;

public record UserPasswordChangedEvent(java.util.UUID userId, java.time.Instant occurredAt) {}

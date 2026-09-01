package com.workflowplatform.core.identityaccess.authentication.domain.event;

public record UserLoggedOutEvent(java.util.UUID userId, java.time.Instant occurredAt) {}

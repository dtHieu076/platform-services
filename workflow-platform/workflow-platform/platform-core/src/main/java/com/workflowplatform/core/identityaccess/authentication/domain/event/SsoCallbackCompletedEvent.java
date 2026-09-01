package com.workflowplatform.core.identityaccess.authentication.domain.event;

public record SsoCallbackCompletedEvent(java.util.UUID userId, String email, java.time.Instant occurredAt) {}

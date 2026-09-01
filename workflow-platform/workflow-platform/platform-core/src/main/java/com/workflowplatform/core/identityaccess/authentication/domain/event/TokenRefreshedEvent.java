package com.workflowplatform.core.identityaccess.authentication.domain.event;

public record TokenRefreshedEvent(java.util.UUID userId, java.time.Instant occurredAt) {}

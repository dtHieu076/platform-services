package com.workflowplatform.core.identityaccess.user.domain.event;

public record UserCreatedEvent(
    java.util.UUID userId, 
    String email, 
    java.time.Instant occurredAt
) {}

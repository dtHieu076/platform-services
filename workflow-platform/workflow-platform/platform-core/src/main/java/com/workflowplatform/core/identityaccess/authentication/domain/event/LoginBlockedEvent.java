package com.workflowplatform.core.identityaccess.authentication.domain.event;

public record LoginBlockedEvent(String email, String ipAddress, java.time.Instant occurredAt) {}

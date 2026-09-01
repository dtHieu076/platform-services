package com.workflowplatform.core.identityaccess.authentication.domain.event;

public record LocalLoginFailedEvent(String email, String ipAddress, java.time.Instant occurredAt) {}

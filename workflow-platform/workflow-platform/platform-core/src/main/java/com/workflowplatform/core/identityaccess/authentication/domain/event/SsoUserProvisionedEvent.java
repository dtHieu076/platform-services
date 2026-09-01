package com.workflowplatform.core.identityaccess.authentication.domain.event;

public record SsoUserProvisionedEvent(java.util.UUID userId, String email, java.time.Instant occurredAt) {}

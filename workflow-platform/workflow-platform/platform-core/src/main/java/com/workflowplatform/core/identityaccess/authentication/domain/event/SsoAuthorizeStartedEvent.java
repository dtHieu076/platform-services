package com.workflowplatform.core.identityaccess.authentication.domain.event;

public record SsoAuthorizeStartedEvent(String state, java.time.Instant occurredAt) {}

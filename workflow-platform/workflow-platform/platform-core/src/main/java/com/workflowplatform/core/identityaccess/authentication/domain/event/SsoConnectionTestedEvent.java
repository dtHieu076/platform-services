package com.workflowplatform.core.identityaccess.authentication.domain.event;

public record SsoConnectionTestedEvent(String issuerUrl, boolean success, java.time.Instant occurredAt) {}

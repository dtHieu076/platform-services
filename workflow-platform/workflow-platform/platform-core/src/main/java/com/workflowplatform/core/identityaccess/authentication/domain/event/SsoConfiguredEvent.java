package com.workflowplatform.core.identityaccess.authentication.domain.event;

public record SsoConfiguredEvent(String provider, String issuerUrl, java.time.Instant occurredAt) {}

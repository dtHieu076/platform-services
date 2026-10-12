package com.workflowplatform.core.identityaccess.authentication.dto.request;

public record ConfigureSsoRequest(
    String provider,
    String issuerUrl,
    String clientId,
    String clientSecret,
    String redirectUri,
    boolean enabled,
    boolean testSucceeded,
    boolean confirmed) {}

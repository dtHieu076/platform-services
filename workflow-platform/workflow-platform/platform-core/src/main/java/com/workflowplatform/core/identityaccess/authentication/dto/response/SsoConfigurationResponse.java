package com.workflowplatform.core.identityaccess.authentication.dto.response;

public record SsoConfigurationResponse(
    boolean configured, boolean enabled, String provider, String issuerUrl, String clientIdMasked) {}

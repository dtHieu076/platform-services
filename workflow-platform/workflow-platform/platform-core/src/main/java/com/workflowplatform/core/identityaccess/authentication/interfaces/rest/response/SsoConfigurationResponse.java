package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response;

public record SsoConfigurationResponse(boolean configured, boolean enabled, String provider, String issuerUrl, String clientIdMasked) {}

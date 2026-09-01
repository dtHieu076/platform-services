package com.workflowplatform.core.identityaccess.authentication.application.view;

public record SsoConfigurationView(boolean configured, boolean enabled, String provider, String issuerUrl, String clientIdMasked) {}

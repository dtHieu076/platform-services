package com.workflowplatform.core.identityaccess.authentication.application.command;

public record ConfigureSsoCommand(String provider, String issuerUrl, String clientId, String clientSecret, String redirectUri, boolean enabled, boolean testSucceeded, boolean confirmed) {}

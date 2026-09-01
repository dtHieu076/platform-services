package com.workflowplatform.core.identityaccess.authentication.application.view;

public record SsoCallbackView(String token, String redirectUrl, java.util.UUID userId, String email) {}

package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response;

public record SsoCallbackResponse(String token, String redirectUrl, java.util.UUID userId, String email) {}

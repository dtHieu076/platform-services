package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.request;

public record CompleteSsoCallbackRequest(String code, String state, String redirectUri) {}

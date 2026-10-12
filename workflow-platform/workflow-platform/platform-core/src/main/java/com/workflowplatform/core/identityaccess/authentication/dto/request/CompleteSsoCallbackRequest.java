package com.workflowplatform.core.identityaccess.authentication.dto.request;

public record CompleteSsoCallbackRequest(String code, String state, String redirectUri) {}

package com.workflowplatform.core.identityaccess.authentication.dto.response;

public record SsoAuthorizeRedirectResponse(String redirectUrl, String state) {}

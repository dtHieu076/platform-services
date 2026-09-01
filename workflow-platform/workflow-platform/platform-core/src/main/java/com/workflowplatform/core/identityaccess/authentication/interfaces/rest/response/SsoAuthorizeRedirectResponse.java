package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response;

public record SsoAuthorizeRedirectResponse(String redirectUrl, String state) {}

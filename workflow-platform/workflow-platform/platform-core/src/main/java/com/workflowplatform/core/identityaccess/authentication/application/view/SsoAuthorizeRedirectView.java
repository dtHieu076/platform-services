package com.workflowplatform.core.identityaccess.authentication.application.view;

public record SsoAuthorizeRedirectView(String redirectUrl, String state) {}

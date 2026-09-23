package com.workflowplatform.core.identityaccess.authentication.application.command;
public record LogoutAuthenticationSessionCommand(String rawRefreshToken,String accessToken) {}

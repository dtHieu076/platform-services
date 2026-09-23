package com.workflowplatform.core.identityaccess.authentication.application.command;
public record RefreshAuthenticationSessionCommand(String rawRefreshToken,String ipAddress,String userAgent) {}

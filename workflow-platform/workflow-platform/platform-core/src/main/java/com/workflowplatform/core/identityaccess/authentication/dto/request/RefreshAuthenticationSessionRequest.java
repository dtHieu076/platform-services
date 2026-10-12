package com.workflowplatform.core.identityaccess.authentication.dto.request;

public record RefreshAuthenticationSessionRequest(String rawRefreshToken, String ipAddress, String userAgent) {}

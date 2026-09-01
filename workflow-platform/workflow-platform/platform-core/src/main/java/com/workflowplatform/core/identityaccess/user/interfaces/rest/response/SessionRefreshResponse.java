package com.workflowplatform.core.identityaccess.user.interfaces.rest.response;

public record SessionRefreshResponse(String accessToken, String refreshToken, java.time.Instant expiresAt) {}

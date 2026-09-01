package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response;

public record TokenRefreshResponse(String token, java.time.Instant expiresAt) {}

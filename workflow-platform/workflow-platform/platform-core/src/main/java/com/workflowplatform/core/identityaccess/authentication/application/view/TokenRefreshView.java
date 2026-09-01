package com.workflowplatform.core.identityaccess.authentication.application.view;

public record TokenRefreshView(String token, java.time.Instant expiresAt) {}

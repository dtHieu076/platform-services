package com.workflowplatform.core.identityaccess.user.application.view;

public record SessionRefreshView(String accessToken, String refreshToken, java.time.Instant expiresAt) {}

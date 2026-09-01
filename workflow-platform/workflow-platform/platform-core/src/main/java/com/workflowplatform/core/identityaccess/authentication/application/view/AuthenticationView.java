package com.workflowplatform.core.identityaccess.authentication.application.view;

public record AuthenticationView(String token, java.util.UUID userId, String email, String displayName, java.util.Set<String> roles, java.util.Set<java.util.UUID> teamIds, boolean mustChangePassword) {}

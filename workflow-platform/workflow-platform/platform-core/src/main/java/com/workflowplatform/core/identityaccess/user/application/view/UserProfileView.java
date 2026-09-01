package com.workflowplatform.core.identityaccess.user.application.view;

public record UserProfileView(java.util.UUID id, String email, String displayName, java.util.Set<String> roles, java.util.Set<java.util.UUID> teamScopeIds, java.time.Instant lastLoginAt) {}

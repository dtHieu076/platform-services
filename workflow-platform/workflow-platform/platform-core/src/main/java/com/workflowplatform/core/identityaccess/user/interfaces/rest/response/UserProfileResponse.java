package com.workflowplatform.core.identityaccess.user.interfaces.rest.response;

public record UserProfileResponse(java.util.UUID id, String email, String displayName, java.util.Set<String> roles, java.util.Set<java.util.UUID> teamScopeIds, java.time.Instant lastLoginAt) {}

package com.workflowplatform.core.identityaccess.user.interfaces.rest.response;

public record UserDetailResponse(java.util.UUID id, String email, String displayName, java.util.Set<String> roles, java.util.Set<java.util.UUID> teamScopeIds, java.util.Map<java.util.UUID,String> teamNames, boolean disabled, java.time.Instant createdAt, java.time.Instant updatedAt, java.time.Instant lastLoginAt) {}

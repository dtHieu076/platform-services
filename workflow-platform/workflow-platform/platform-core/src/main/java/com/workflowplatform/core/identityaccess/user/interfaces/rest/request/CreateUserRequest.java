package com.workflowplatform.core.identityaccess.user.interfaces.rest.request;

public record CreateUserRequest(String email, String displayName, java.util.Set<String> roles, java.util.Set<java.util.UUID> teamScopeIds, boolean sendInvitation) {}

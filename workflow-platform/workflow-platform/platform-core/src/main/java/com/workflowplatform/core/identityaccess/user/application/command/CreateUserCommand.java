package com.workflowplatform.core.identityaccess.user.application.command;

public record CreateUserCommand(String email, String displayName, java.util.Set<String> roles, java.util.Set<java.util.UUID> teamScopeIds, boolean sendInvitation) {}

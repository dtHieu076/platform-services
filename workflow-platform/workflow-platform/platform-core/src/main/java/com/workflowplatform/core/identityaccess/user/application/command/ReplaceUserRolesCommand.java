package com.workflowplatform.core.identityaccess.user.application.command;

public record ReplaceUserRolesCommand(java.util.UUID userId, java.util.Set<String> roles) {}

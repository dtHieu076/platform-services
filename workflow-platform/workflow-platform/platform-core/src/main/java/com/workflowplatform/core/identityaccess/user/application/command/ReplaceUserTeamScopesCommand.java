package com.workflowplatform.core.identityaccess.user.application.command;

public record ReplaceUserTeamScopesCommand(java.util.UUID userId, java.util.Set<java.util.UUID> teamIds) {}

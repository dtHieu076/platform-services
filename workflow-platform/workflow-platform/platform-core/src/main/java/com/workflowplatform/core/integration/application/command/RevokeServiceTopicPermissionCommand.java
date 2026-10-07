package com.workflowplatform.core.integration.application.command;
import java.util.UUID;
public record RevokeServiceTopicPermissionCommand(String environment, UUID serviceId, UUID permissionId, UUID actorId) {}

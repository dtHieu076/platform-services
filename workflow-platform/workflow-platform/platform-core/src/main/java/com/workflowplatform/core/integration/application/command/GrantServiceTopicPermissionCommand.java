package com.workflowplatform.core.integration.application.command;

import java.util.UUID;

public record GrantServiceTopicPermissionCommand(
    String environment, UUID serviceId, UUID topicId, UUID actorId) {}

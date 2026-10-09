package com.workflowplatform.core.processinstance.application.command;

import java.util.UUID;

public record SuspendProcessInstanceCommand(
    UUID environmentId, UUID processInstanceId, UUID actorId) {}

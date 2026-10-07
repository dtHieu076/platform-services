package com.workflowplatform.core.integration.application.command;

import java.util.UUID;

public record ActivateServiceCommand(
    String environment, UUID serviceId, String reason, UUID actorId) {}

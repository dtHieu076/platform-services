package com.workflowplatform.core.processinstance.application.query;

import java.util.UUID;

public record GetProcessInstanceByIdQuery(UUID environmentId, UUID processInstanceId) {}

package com.workflowplatform.core.processinstance.application.query;

import java.util.UUID;

public record ListBpmnTargetElementsQuery(UUID environmentId, UUID processInstanceId) {}

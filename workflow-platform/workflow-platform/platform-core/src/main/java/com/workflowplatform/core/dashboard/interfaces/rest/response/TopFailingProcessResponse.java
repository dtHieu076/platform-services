package com.workflowplatform.core.dashboard.interfaces.rest.response;

import java.util.UUID;

public record TopFailingProcessResponse(UUID processDefinitionId, String processName, Long failureCount) {
}

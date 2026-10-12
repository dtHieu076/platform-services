package com.workflowplatform.core.dashboard.dto.response;

import java.util.UUID;

public record TopFailingProcessResponse(
    UUID processDefinitionId, String processName, Long failureCount) {}

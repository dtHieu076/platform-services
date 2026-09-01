package com.workflowplatform.core.dashboard.application.view;

import java.util.UUID;

public record TopFailingProcessView(UUID processDefinitionId, String processName, Long failureCount) {
}

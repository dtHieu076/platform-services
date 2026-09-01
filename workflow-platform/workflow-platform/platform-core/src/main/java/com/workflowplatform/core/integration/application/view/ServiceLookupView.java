package com.workflowplatform.core.integration.application.view;

import java.util.UUID;

public record ServiceLookupView(UUID id, String name, String displayName, String status, String connectionStatus) {
}

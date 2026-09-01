package com.workflowplatform.core.integration.application.query;

import java.util.UUID;

public record ListServiceProcessPermissionsQuery(String environment, UUID serviceId) {
}

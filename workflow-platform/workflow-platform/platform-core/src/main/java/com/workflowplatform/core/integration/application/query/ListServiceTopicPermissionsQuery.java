package com.workflowplatform.core.integration.application.query;

import java.util.UUID;

public record ListServiceTopicPermissionsQuery(String environment, UUID serviceId) {
}

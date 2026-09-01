package com.workflowplatform.core.integration.application.query;

import java.util.UUID;

public record ListServiceHealthChecksQuery(String environment, UUID serviceId, int limit) {
}

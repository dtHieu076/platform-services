package com.workflowplatform.core.worker.application.query;

import java.util.UUID;

public record ListWorkersQuery(String environment, UUID serviceId, String topic) {
}

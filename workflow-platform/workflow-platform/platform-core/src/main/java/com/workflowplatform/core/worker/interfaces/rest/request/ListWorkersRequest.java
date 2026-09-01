package com.workflowplatform.core.worker.interfaces.rest.request;

import java.util.UUID;

public record ListWorkersRequest(String environment, UUID serviceId, String topic) {
}

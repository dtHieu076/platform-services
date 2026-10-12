package com.workflowplatform.core.worker.dto.request;

import java.util.UUID;

public record ListWorkersRequest(UUID environmentId, UUID serviceId, String topic) {}

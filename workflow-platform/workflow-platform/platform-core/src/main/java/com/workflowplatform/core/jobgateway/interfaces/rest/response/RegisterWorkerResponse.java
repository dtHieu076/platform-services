package com.workflowplatform.core.jobgateway.interfaces.rest.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RegisterWorkerResponse(String workerId, UUID serviceId, String serviceName, List<String> grantedTopics,
        List<String> rejectedTopics, Instant registeredAt) {
}

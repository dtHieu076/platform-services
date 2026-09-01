package com.workflowplatform.core.jobgateway.application.view;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RegisterWorkerView(
        String workerId,
        UUID serviceId,
        String serviceName,
        List<String> grantedTopics,
        List<String> rejectedTopics,
        Instant registeredAt) {
    public RegisterWorkerView {
        grantedTopics = grantedTopics == null ? List.of() : List.copyOf(grantedTopics);
        rejectedTopics = rejectedTopics == null ? List.of() : List.copyOf(rejectedTopics);
    }
}

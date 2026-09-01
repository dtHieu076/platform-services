package com.workflowplatform.core.jobgateway.domain.model;

import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.WorkerId;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record WorkerRegistration(
        WorkerId workerId,
        ServicePrincipal servicePrincipal,
        List<WorkerTopicGrant> topicGrants,
        MaxJobs maxJobs,
        JobTimeout jobTimeout,
        Map<String, Object> metadata,
        Instant registeredAt) {
    public WorkerRegistration {
        topicGrants = topicGrants == null ? List.of() : List.copyOf(topicGrants);
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}

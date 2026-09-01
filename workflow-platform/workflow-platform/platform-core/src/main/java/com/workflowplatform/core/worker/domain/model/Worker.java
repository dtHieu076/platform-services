package com.workflowplatform.core.worker.domain.model;

import com.workflowplatform.core.worker.domain.valueobject.EnvironmentId;
import com.workflowplatform.core.worker.domain.valueobject.GrantedTopics;
import com.workflowplatform.core.worker.domain.valueobject.JobTimeoutMs;
import com.workflowplatform.core.worker.domain.valueobject.LastHeartbeat;
import com.workflowplatform.core.worker.domain.valueobject.MaxJobs;
import com.workflowplatform.core.worker.domain.valueobject.ServiceId;
import com.workflowplatform.core.worker.domain.valueobject.ServiceName;
import com.workflowplatform.core.worker.domain.valueobject.WorkerId;
import com.workflowplatform.core.worker.domain.valueobject.WorkerMetadata;
import com.workflowplatform.core.worker.domain.valueobject.WorkerRegisteredAt;
import java.util.Objects;

public record Worker(
        WorkerId workerId,
        ServiceId serviceId,
        EnvironmentId environmentId,
        ServiceName serviceName,
        GrantedTopics grantedTopics,
        MaxJobs maxJobs,
        JobTimeoutMs jobTimeoutMs,
        WorkerRegisteredAt registeredAt,
        WorkerMetadata metadata,
        LastHeartbeat lastHeartbeat) {

    public Worker {
        Objects.requireNonNull(workerId, "workerId");
        Objects.requireNonNull(serviceId, "serviceId");
        Objects.requireNonNull(environmentId, "environmentId");
        Objects.requireNonNull(grantedTopics, "grantedTopics");
        Objects.requireNonNull(registeredAt, "registeredAt");
        Objects.requireNonNull(metadata, "metadata");
        Objects.requireNonNull(lastHeartbeat, "lastHeartbeat");
    }
}

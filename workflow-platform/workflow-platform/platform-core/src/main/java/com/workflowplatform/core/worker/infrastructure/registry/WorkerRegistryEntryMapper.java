package com.workflowplatform.core.worker.infrastructure.registry;

import com.workflowplatform.core.worker.domain.model.Worker;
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

public final class WorkerRegistryEntryMapper {
    public WorkerRegistryEntry toEntry(Worker worker) {
        return new WorkerRegistryEntry(
                worker.workerId().value(),
                worker.serviceId().value(),
                worker.environmentId().value(),
                worker.serviceName() == null ? null : worker.serviceName().value(),
                worker.grantedTopics().values(),
                worker.maxJobs() == null ? null : worker.maxJobs().value(),
                worker.jobTimeoutMs() == null ? null : worker.jobTimeoutMs().value(),
                worker.registeredAt().value(),
                worker.metadata().values(),
                worker.lastHeartbeat().value());
    }

    public Worker toDomain(WorkerRegistryEntry entry) {
        return new Worker(
                WorkerId.of(entry.workerId()),
                ServiceId.of(entry.serviceId()),
                EnvironmentId.of(entry.environmentId()),
                ServiceName.of(entry.serviceName()),
                GrantedTopics.of(entry.grantedTopics()),
                MaxJobs.of(entry.maxJobs()),
                JobTimeoutMs.of(entry.jobTimeoutMs()),
                WorkerRegisteredAt.of(entry.registeredAt()),
                WorkerMetadata.of(entry.metadata()),
                LastHeartbeat.of(entry.lastHeartbeat()));
    }
}

package com.workflowplatform.core.worker.application.usecase;

import com.workflowplatform.core.worker.application.command.RegisterWorkerCommand;
import com.workflowplatform.core.worker.application.mapper.WorkerViewMapper;
import com.workflowplatform.core.worker.application.port.in.RegisterWorkerUseCase;
import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import com.workflowplatform.core.worker.application.view.ActiveWorkerView;
import com.workflowplatform.core.worker.domain.model.Worker;
import com.workflowplatform.core.worker.domain.policy.WorkerRegistrationPolicy;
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
import java.time.Instant;
import java.util.Objects;

public final class RegisterWorkerHandler implements RegisterWorkerUseCase {
    private final WorkerRegistryPort registry;
    private final WorkerRegistrationPolicy policy;
    private final WorkerViewMapper mapper;

    public RegisterWorkerHandler(WorkerRegistryPort registry, WorkerRegistrationPolicy policy, WorkerViewMapper mapper) {
        this.registry = registry;
        this.policy = policy;
        this.mapper = mapper;
    }

    @Override
    public ActiveWorkerView execute(RegisterWorkerCommand command) {
        Objects.requireNonNull(command, "command");
        WorkerId workerId = WorkerId.of(command.workerId());
        ServiceId serviceId = ServiceId.of(command.serviceId());
        EnvironmentId environmentId = EnvironmentId.of(command.environmentId());
        registry.findActiveById(workerId).ifPresent(existing -> policy.requireSameOwner(existing, serviceId, environmentId));
        Instant registeredAt = Objects.requireNonNull(command.registeredAt(), "registeredAt");
        Worker worker = new Worker(
                workerId,
                serviceId,
                environmentId,
                ServiceName.of(command.serviceName()),
                GrantedTopics.of(command.grantedTopics()),
                MaxJobs.of(command.maxJobs()),
                JobTimeoutMs.of(command.jobTimeoutMs()),
                WorkerRegisteredAt.of(registeredAt),
                WorkerMetadata.of(command.metadata()),
                LastHeartbeat.of(registeredAt));
        return mapper.toActiveView(registry.register(worker));
    }
}

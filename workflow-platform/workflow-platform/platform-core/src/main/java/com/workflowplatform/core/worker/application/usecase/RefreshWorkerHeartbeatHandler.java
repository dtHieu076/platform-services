package com.workflowplatform.core.worker.application.usecase;

import com.workflowplatform.core.worker.application.command.RefreshWorkerHeartbeatCommand;
import com.workflowplatform.core.worker.application.port.in.RefreshWorkerHeartbeatUseCase;
import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import com.workflowplatform.core.worker.application.view.WorkerHeartbeatView;
import com.workflowplatform.core.worker.domain.policy.WorkerHeartbeatPolicy;
import com.workflowplatform.core.worker.domain.valueobject.EnvironmentId;
import com.workflowplatform.core.worker.domain.valueobject.LastHeartbeat;
import com.workflowplatform.core.worker.domain.valueobject.ServiceId;
import com.workflowplatform.core.worker.domain.valueobject.WorkerId;
import com.workflowplatform.core.worker.domain.valueobject.WorkerMetadata;
import java.util.Objects;

public final class RefreshWorkerHeartbeatHandler implements RefreshWorkerHeartbeatUseCase {

    private final WorkerRegistryPort registry;
    private final WorkerHeartbeatPolicy policy;

    public RefreshWorkerHeartbeatHandler(WorkerRegistryPort registry, WorkerHeartbeatPolicy policy) {
        this.registry = registry;
        this.policy = policy;
    }

    @Override
    public WorkerHeartbeatView execute(RefreshWorkerHeartbeatCommand command) {
        Objects.requireNonNull(command, "command");
        WorkerId workerId = WorkerId.of(command.workerId());
        ServiceId serviceId = ServiceId.of(command.serviceId());
        EnvironmentId environmentId = EnvironmentId.of(command.environmentId());

        var existing = registry.findActiveById(workerId);
        if (existing.isEmpty()) {
            return WorkerHeartbeatView.notRegistered();
        }

        policy.requireOwner(existing.get(), serviceId, environmentId);

        var refreshed = registry.refreshHeartbeat(
                workerId,
                serviceId,
                environmentId,
                LastHeartbeat.of(Objects.requireNonNull(command.heartbeatAt(), "heartbeatAt")),
                WorkerMetadata.of(command.metadata())
        );

        return refreshed
                .map(worker -> WorkerHeartbeatView.acknowledged(worker.lastHeartbeat().value()))
                .orElseGet(WorkerHeartbeatView::notRegistered);
    }
}
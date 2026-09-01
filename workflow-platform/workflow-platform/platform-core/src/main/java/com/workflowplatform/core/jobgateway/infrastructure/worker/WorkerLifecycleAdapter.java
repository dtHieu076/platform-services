package com.workflowplatform.core.jobgateway.infrastructure.worker;

import com.workflowplatform.core.jobgateway.application.port.out.WorkerLifecyclePort;
import com.workflowplatform.core.jobgateway.domain.model.WorkerRegistration;
import com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant;
import com.workflowplatform.core.worker.application.command.RefreshWorkerHeartbeatCommand;
import com.workflowplatform.core.worker.application.command.RegisterWorkerCommand;
import com.workflowplatform.core.worker.application.port.in.GetActiveWorkerUseCase;
import com.workflowplatform.core.worker.application.port.in.RefreshWorkerHeartbeatUseCase;
import com.workflowplatform.core.worker.application.port.in.RegisterWorkerUseCase;
import com.workflowplatform.core.worker.application.query.GetActiveWorkerQuery;
import com.workflowplatform.core.worker.application.view.ActiveWorkerView;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class WorkerLifecycleAdapter implements WorkerLifecyclePort {
    private final RegisterWorkerUseCase register;
    private final RefreshWorkerHeartbeatUseCase heartbeat;
    private final GetActiveWorkerUseCase getActive;

    public WorkerLifecycleAdapter(
            RegisterWorkerUseCase register,
            RefreshWorkerHeartbeatUseCase heartbeat,
            GetActiveWorkerUseCase getActive) {
        this.register = register;
        this.heartbeat = heartbeat;
        this.getActive = getActive;
    }

    @Override
    public ActiveWorker register(WorkerRegistration registration) {
        var principal = registration.servicePrincipal();
        ActiveWorkerView view = register.execute(new RegisterWorkerCommand(
                registration.workerId().value(),
                principal.serviceId().value(),
                principal.environmentId(),
                principal.serviceName(),
                registration.topicGrants().stream()
                        .filter(WorkerTopicGrant::granted)
                        .map(grant -> grant.topicName().value())
                        .toList(),
                registration.maxJobs().value(),
                registration.jobTimeout().millis(),
                registration.metadata(),
                registration.registeredAt()));
        return toActiveWorker(view);
    }

    @Override
    public Optional<ActiveWorker> findActive(String workerId) {
        return getActive.execute(new GetActiveWorkerQuery(workerId)).map(this::toActiveWorker);
    }

    @Override
    public HeartbeatResult heartbeat(
            String workerId,
            UUID serviceId,
            UUID environmentId,
            Map<String, Object> metadata,
            Instant heartbeatAt) {
        var result = heartbeat.execute(new RefreshWorkerHeartbeatCommand(
                workerId, serviceId, environmentId, metadata, heartbeatAt));
        return new HeartbeatResult(result.acknowledged(), result.requiresReregister(), result.lastHeartbeat());
    }

    private ActiveWorker toActiveWorker(ActiveWorkerView view) {
        return new ActiveWorker(
                view.workerId(),
                view.serviceId(),
                view.environmentId(),
                view.grantedTopics(),
                view.registeredAt(),
                view.lastHeartbeat());
    }
}

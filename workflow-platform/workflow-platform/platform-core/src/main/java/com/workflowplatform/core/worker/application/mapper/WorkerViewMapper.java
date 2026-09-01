package com.workflowplatform.core.worker.application.mapper;

import com.workflowplatform.core.worker.application.view.ActiveWorkerView;
import com.workflowplatform.core.worker.application.view.WorkerView;
import com.workflowplatform.core.worker.domain.model.Worker;

public final class WorkerViewMapper {
    public WorkerView toView(Worker worker) {
        return new WorkerView(
                worker.workerId().value(),
                worker.serviceId().value(),
                worker.serviceName() == null ? null : worker.serviceName().value(),
                worker.grantedTopics().values(),
                worker.maxJobs() == null ? null : worker.maxJobs().value(),
                worker.jobTimeoutMs() == null ? null : worker.jobTimeoutMs().value(),
                worker.registeredAt().value(),
                worker.metadata().values(),
                worker.lastHeartbeat().value());
    }

    public ActiveWorkerView toActiveView(Worker worker) {
        return new ActiveWorkerView(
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
}

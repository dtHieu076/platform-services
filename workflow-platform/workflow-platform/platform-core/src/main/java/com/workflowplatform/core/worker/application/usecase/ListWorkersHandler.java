package com.workflowplatform.core.worker.application.usecase;

import com.workflowplatform.core.worker.application.mapper.WorkerViewMapper;
import com.workflowplatform.core.worker.application.port.in.ListWorkersUseCase;
import com.workflowplatform.core.worker.application.port.out.WorkerEnvironmentPort;
import com.workflowplatform.core.worker.application.port.out.WorkerRegistryPort;
import com.workflowplatform.core.worker.application.query.ListWorkersQuery;
import com.workflowplatform.core.worker.application.view.WorkerView;
import com.workflowplatform.core.worker.domain.policy.WorkerFilterPolicy;
import java.util.List;
import java.util.UUID;

public final class ListWorkersHandler implements ListWorkersUseCase {
    private final WorkerEnvironmentPort environments;
    private final WorkerRegistryPort registry;
    private final WorkerFilterPolicy filterPolicy;
    private final WorkerViewMapper mapper;

    public ListWorkersHandler(
            WorkerEnvironmentPort environments,
            WorkerRegistryPort registry,
            WorkerFilterPolicy filterPolicy,
            WorkerViewMapper mapper) {
        this.environments = environments;
        this.registry = registry;
        this.filterPolicy = filterPolicy;
        this.mapper = mapper;
    }

    @Override
    public List<WorkerView> execute(ListWorkersQuery query) {
        UUID environmentId = query.environment() == null || query.environment().isBlank()
                ? null
                : environments.resolve(query.environment());
        return registry.findActiveWorkers().stream()
                .filter(worker -> filterPolicy.matchesEnvironment(worker, environmentId))
                .filter(worker -> filterPolicy.matchesService(worker, query.serviceId()))
                .filter(worker -> filterPolicy.matchesTopic(worker, query.topic()))
                .map(mapper::toView)
                .toList();
    }
}

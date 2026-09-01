package com.workflowplatform.core.integration.infrastructure.persistence.adapter;

import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceQueryPort;
import com.workflowplatform.core.integration.application.query.GetServiceByIdQuery;
import com.workflowplatform.core.integration.application.query.ListServicesQuery;
import com.workflowplatform.core.integration.application.query.LookupServicesQuery;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import com.workflowplatform.core.integration.application.view.ServiceLookupView;
import com.workflowplatform.core.integration.application.view.ServicePageView;
import com.workflowplatform.core.integration.application.view.ServiceView;
import com.workflowplatform.core.integration.domain.model.Service;
import com.workflowplatform.core.integration.infrastructure.persistence.mapper.ServiceJpaMapper;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceSpringDataRepository;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;

public final class JpaServiceQueryAdapter implements ServiceQueryPort {

    private final ServiceSpringDataRepository repository;
    private final ServiceJpaMapper mapper;
    private final EnvironmentResolverPort environments;

    public JpaServiceQueryAdapter(
            ServiceSpringDataRepository repository,
            ServiceJpaMapper mapper,
            EnvironmentResolverPort environments) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.environments = Objects.requireNonNull(environments, "environments");
    }

    @Override
    public ServicePageView list(ListServicesQuery query) {
        var environmentId = environments.resolve(query.environment());
        var page = repository.findByEnvironmentIdAndDeletedAtIsNull(
                environmentId,
                PageRequest.of(Math.max(0, query.page() - 1), Math.max(1, query.pageSize())));
        return new ServicePageView(
                page.stream().map(mapper::toDomain).map(this::toView).toList(),
                page.getTotalElements(),
                query.page(),
                query.pageSize());
    }

    @Override
    public ServiceDetailView detail(GetServiceByIdQuery query) {
        var environmentId = environments.resolve(query.environment());
        return repository.findByIdAndEnvironmentId(query.serviceId(), environmentId)
                .map(mapper::toDomain)
                .map(service -> new ServiceDetailView(toView(service), List.of(), List.of(), List.of(), List.of()))
                .orElseThrow();
    }

    @Override
    public List<ServiceLookupView> lookup(LookupServicesQuery query) {
        var page = list(new ListServicesQuery(query.environment(), 1, Math.max(1, query.limit()), query.search(), null, null, null));
        return page.items().stream()
                .map(view -> new ServiceLookupView(view.id(), view.name(), view.displayName(), view.status(), view.connectionStatus()))
                .toList();
    }

    private ServiceView toView(Service service) {
        return new ServiceView(
                service.id().value(),
                service.environmentId(),
                service.name().value(),
                service.displayName().value(),
                service.description() == null ? null : service.description().value(),
                service.ownerTeamId(),
                service.status().dbValue(),
                service.communicationMode().dbValue(),
                service.kafkaCommandTopic() == null ? null : service.kafkaCommandTopic().value(),
                service.kafkaResultTopic() == null ? null : service.kafkaResultTopic().value(),
                service.maxConcurrentTasks() == null ? null : service.maxConcurrentTasks().value(),
                service.maxTasksPerSecond() == null ? null : service.maxTasksPerSecond().value(),
                service.lastHeartbeatAt(),
                service.connectionStatus().dbValue(),
                service.createdAt(),
                service.updatedAt());
    }
}

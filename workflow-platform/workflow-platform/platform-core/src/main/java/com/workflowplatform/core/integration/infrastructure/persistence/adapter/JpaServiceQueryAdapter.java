package com.workflowplatform.core.integration.infrastructure.persistence.adapter;

import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.ServiceQueryPort;
import com.workflowplatform.core.integration.application.port.out.ServiceWorkerCountPort;
import com.workflowplatform.core.integration.application.port.out.TeamLookupPort;
import com.workflowplatform.core.integration.application.query.GetServiceByIdQuery;
import com.workflowplatform.core.integration.application.query.ListServicesQuery;
import com.workflowplatform.core.integration.application.query.LookupServicesQuery;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import com.workflowplatform.core.integration.application.view.ServiceListItemView;
import com.workflowplatform.core.integration.application.view.ServiceLookupView;
import com.workflowplatform.core.integration.application.view.ServicePageView;
import com.workflowplatform.core.integration.application.view.ServiceView;
import com.workflowplatform.core.integration.domain.model.Service;
import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceJpaEntity;
import com.workflowplatform.core.integration.infrastructure.persistence.mapper.ServiceJpaMapper;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceSpringDataRepository;
import com.workflowplatform.core.integration.infrastructure.persistence.specification.ServiceJpaSpecification;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

public final class JpaServiceQueryAdapter implements ServiceQueryPort {

    private final ServiceSpringDataRepository repository;
    private final ServiceJpaMapper mapper;
    private final EnvironmentResolverPort environments;
    private final TeamLookupPort teams;
    private final ServiceWorkerCountPort workers;
    private final Clock clock;
    private final Duration heartbeatTimeout;

    public JpaServiceQueryAdapter(ServiceSpringDataRepository repository, ServiceJpaMapper mapper, EnvironmentResolverPort environments,
            TeamLookupPort teams, ServiceWorkerCountPort workers, Clock clock, Duration heartbeatTimeout) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.environments = Objects.requireNonNull(environments, "environments");
        this.teams = Objects.requireNonNull(teams, "teams");
        this.workers = Objects.requireNonNull(workers, "workers");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.heartbeatTimeout = requirePositiveDuration(heartbeatTimeout);
    }

    @Override
    public ServicePageView list(ListServicesQuery query) {
        Objects.requireNonNull(query, "query");

        Instant now = clock.instant();
        Instant connectionCutoff = now.minus(heartbeatTimeout);

        PageRequest pageRequest = PageRequest.of(query.page() - 1, query.pageSize(),
                Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.asc("id")));

        var specification = ServiceJpaSpecification.fromQuery(query, connectionCutoff);
        var page = repository.findAll(specification, pageRequest);
        List<ServiceJpaEntity> entities = page.getContent();
        Map<UUID, Long> workerCounts = loadWorkerCounts(query.environmentId(), entities.stream().map(ServiceJpaEntity::getId).toList());
        List<ServiceListItemView> items = entities.stream().map(entity -> toListItem(entity, now, workerCounts)).toList();

        return new ServicePageView(items, page.getTotalElements(), query.page(), query.pageSize());
    }

    @Override
    public ServiceDetailView detail(GetServiceByIdQuery query) {
        UUID environmentId = environments.resolve(query.environment());

        return repository.findByIdAndEnvironmentId(query.serviceId(), environmentId).map(mapper::toDomain)
                .map(service -> new ServiceDetailView(toView(service), List.of(), List.of(), List.of(), List.of())).orElseThrow();
    }

    @Override
    public List<ServiceLookupView> lookup(LookupServicesQuery query) {
        UUID environmentId = environments.resolve(query.environment());

        int limit = Math.max(1, Math.min(query.limit(), 50));
        String search = normalize(query.search());
        var page = repository.findAll(
                ServiceJpaSpecification.fromQuery(new ListServicesQuery(environmentId, 1, limit, search, null, null, null),
                        clock.instant().minus(heartbeatTimeout)),
                PageRequest.of(0, limit, Sort.by(Sort.Order.asc("displayName"), Sort.Order.asc("id"))));

        Instant now = clock.instant();

        return page.getContent().stream().map(entity -> new ServiceLookupView(entity.getId(), entity.getName(), entity.getDisplayName(),
                entity.getStatus(), assessConnectionStatus(entity.getLastHeartbeatAt(), now))).toList();
    }

    @Override
    public boolean existsByEnvironmentAndServiceId(UUID environmentId, String serviceId) {
        Objects.requireNonNull(environmentId, "environmentId");

        String normalizedServiceId = normalize(serviceId);

        if (normalizedServiceId == null) {
            return false;
        }

        return repository.existsByEnvironmentIdAndNameAndDeletedAtIsNull(environmentId, normalizedServiceId.toLowerCase());
    }

    private ServiceListItemView toListItem(ServiceJpaEntity entity, Instant now, Map<UUID, Long> workerCounts) {
        String ownerTeamName = entity.getOwnerTeamId() == null ? null
                : teams.findSummary(entity.getOwnerTeamId()).map(summary -> summary.displayName()).orElse(null);

        return new ServiceListItemView(entity.getId(), entity.getName(), entity.getDisplayName(), entity.getOwnerTeamId(), ownerTeamName,
                entity.getCommunicationMode(), entity.getStatus(), entity.getLastHeartbeatAt(),
                assessConnectionStatus(entity.getLastHeartbeatAt(), now), workerCounts.get(entity.getId()));
    }

    private Map<UUID, Long> loadWorkerCounts(UUID environmentId, Collection<UUID> serviceIds) {
        try {
            return workers.countActiveWorkers(environmentId, serviceIds);
        } catch (RuntimeException exception) {
            /*
             * Registry không khả dụng không được làm hỏng
             * toàn bộ danh sách Service.
             *
             * Map rỗng làm activeWorkerCount trở thành null,
             * đúng contract partial-data đã duyệt.
             */
            return Map.of();
        }
    }

    private String assessConnectionStatus(Instant lastHeartbeatAt, Instant now) {
        if (lastHeartbeatAt == null) {
            return "unknown";
        }

        Instant cutoff = now.minus(heartbeatTimeout);

        return lastHeartbeatAt.isBefore(cutoff) ? "offline" : "online";
    }

    private ServiceView toView(Service service) {
        return new ServiceView(service.id().value(), service.environmentId(), service.name().value(), service.displayName().value(),
                        service.description() == null ? null : service.description().value(), service.ownerTeamId(), service.status().dbValue(),
                service.communicationMode().dbValue(), service.kafkaCommandTopic() == null ? null : service.kafkaCommandTopic().value(),
                service.kafkaResultTopic() == null ? null : service.kafkaResultTopic().value(),
                service.maxConcurrentTasks() == null ? null : service.maxConcurrentTasks().value(),
                service.maxTasksPerSecond() == null ? null : service.maxTasksPerSecond().value(), service.lastHeartbeatAt(),
                service.connectionStatus().dbValue(), service.createdAt(), service.updatedAt());
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static Duration requirePositiveDuration(Duration value) {
        Objects.requireNonNull(value, "heartbeatTimeout");

        if (value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException("SERVICE_HEARTBEAT_TIMEOUT_MUST_BE_POSITIVE");
        }

        return value;
    }
}
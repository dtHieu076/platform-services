package com.workflowplatform.core.integration.infrastructure.persistence.adapter;

import com.workflowplatform.core.integration.application.port.out.*;
import com.workflowplatform.core.integration.application.query.*;
import com.workflowplatform.core.integration.application.view.*;
import com.workflowplatform.core.integration.domain.model.Service;
import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceJpaEntity;
import com.workflowplatform.core.integration.infrastructure.persistence.mapper.ServiceJpaMapper;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceSpringDataRepository;
import com.workflowplatform.core.integration.infrastructure.persistence.specification.ServiceJpaSpecification;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
public final class JpaServiceQueryAdapter implements ServiceQueryPort {

  private final ServiceSpringDataRepository repository;
  private final ServiceJpaMapper mapper;
  private final EnvironmentResolverPort environments;
  private final TeamLookupPort teams;
  private final ServiceWorkerCountPort workers;
  private final ServiceTopicWorkerCountPort topicWorkers;
  private final ServiceProcessParticipationPort participations;
  private final ServiceTopicPermissionRepositoryPort topicPermissions;
  private final ServiceCredentialRepositoryPort credentials;
  private final ServiceHealthCheckRepositoryPort healthChecks;
  private final ClockPort clock;
  private final Duration heartbeatTimeout;

  private static final String CONNECTION_ONLINE = "online";
  private static final String CONNECTION_OFFLINE = "offline";
  private static final String CONNECTION_UNKNOWN = "unknown";

  public JpaServiceQueryAdapter(
      ServiceSpringDataRepository repository,
      ServiceJpaMapper mapper,
      EnvironmentResolverPort environments,
      TeamLookupPort teams,
      ServiceWorkerCountPort workers,
      ServiceTopicWorkerCountPort topicWorkers,
      ServiceProcessParticipationPort participations,
      ServiceTopicPermissionRepositoryPort topicPermissions,
      ServiceCredentialRepositoryPort credentials,
      ServiceHealthCheckRepositoryPort healthChecks,
      ClockPort clock,
      Duration heartbeatTimeout) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.mapper = Objects.requireNonNull(mapper, "mapper");
    this.environments = Objects.requireNonNull(environments, "environments");
    this.teams = Objects.requireNonNull(teams, "teams");
    this.workers = Objects.requireNonNull(workers, "workers");
    this.topicWorkers = Objects.requireNonNull(topicWorkers, "topicWorkers");
    this.participations = Objects.requireNonNull(participations, "participations");
    this.topicPermissions = Objects.requireNonNull(topicPermissions, "topicPermissions");
    this.credentials = Objects.requireNonNull(credentials, "credentials");
    this.healthChecks = Objects.requireNonNull(healthChecks, "healthChecks");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.heartbeatTimeout = requirePositiveDuration(heartbeatTimeout);
  }

  @Override
  public ServicePageView list(ListServicesQuery query) {
    Objects.requireNonNull(query, "query");
    Instant connectionCutoff = clock.now().minus(heartbeatTimeout);
    PageRequest pageRequest =
        PageRequest.of(
            query.page() - 1,
            query.pageSize(),
            Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.asc("id")));
    var page =
        repository.findAll(ServiceJpaSpecification.fromQuery(query, connectionCutoff), pageRequest);
    List<ServiceJpaEntity> entities = page.getContent();
    Map<UUID, Long> workerCounts =
        loadWorkerCounts(
            query.environmentId(), entities.stream().map(ServiceJpaEntity::getId).toList());
    List<ServiceListItemView> items =
        entities.stream().map(entity -> toListItem(entity, workerCounts)).toList();
    return new ServicePageView(items, page.getTotalElements(), query.page(), query.pageSize());
  }

  @Override
  public ServiceDetailView detail(GetServiceByIdQuery query) {
    Objects.requireNonNull(query, "query");
    UUID environmentId = environments.resolve(query.environment());
    Service service =
        repository
            .findByIdAndEnvironmentId(query.serviceId(), environmentId)
            .map(mapper::toDomain)
            .orElseThrow();

    // Topic-level worker counts — dùng cho process participation và orphan views
    List<ServiceTopicPermissionView> permissions = topicPermissions.list(query.serviceId());
    Map<String, Long> workerCounts =
        loadTopicWorkerCounts(
            environmentId,
            query.serviceId(),
            permissions.stream().map(ServiceTopicPermissionView::topicName).toList());

    // Service-level worker count — dùng cho connectionStatus trong toView(...)
    Map<UUID, Long> serviceWorkerCounts =
        workers.countActiveWorkers(environmentId, List.of(query.serviceId()));

    List<ServiceProcessReferenceView> references =
        participations.findLatestReferences(
            environmentId, permissions.stream().map(ServiceTopicPermissionView::topicId).toList());
    Map<UUID, List<ServiceProcessReferenceView>> referencesByTopic =
        references.stream()
            .collect(
                Collectors.groupingBy(
                    ServiceProcessReferenceView::topicId, LinkedHashMap::new, Collectors.toList()));

    List<ServiceProcessParticipationView> processViews =
        buildProcessParticipations(permissions, references, workerCounts);
    List<OrphanServiceTopicPermissionView> orphanViews =
        permissions.stream()
            .filter(permission -> !referencesByTopic.containsKey(permission.topicId()))
            .map(
                permission ->
                    new OrphanServiceTopicPermissionView(
                        permission.id(),
                        permission.topicId(),
                        permission.topicName(),
                        permission.grantedAt(),
                        permission.grantedBy(),
                        workerCounts.get(permission.topicName())))
            .toList();

    List<ServiceCredentialView> credentialViews =
        credentials.findByServiceId(query.serviceId()).stream()
            .map(
                credential ->
                    new ServiceCredentialView(
                        credential.id().value(),
                        query.serviceId(),
                        credential.label(),
                        credential.apiKeyPrefix().value(),
                        credential.issuedAt(),
                        credential.expiresAt(),
                        credential.revokedAt(),
                        credential.issuedBy()))
            .toList();
    List<ServiceHealthCheckView> healthCheckViews =
        healthChecks.list(
            new ListServiceHealthChecksQuery(query.environment(), query.serviceId(), 20));

    return new ServiceDetailView(
        toView(service, serviceWorkerCounts),
        credentialViews,
        processViews,
        orphanViews,
        healthCheckViews);
  }

  private List<ServiceProcessParticipationView> buildProcessParticipations(
      List<ServiceTopicPermissionView> permissions,
      List<ServiceProcessReferenceView> references,
      Map<String, Long> workerCounts) {
    Map<UUID, ServiceTopicPermissionView> permissionByTopicId =
        permissions.stream()
            .collect(
                Collectors.toMap(
                    ServiceTopicPermissionView::topicId,
                    Function.identity(),
                    (left, right) -> left,
                    LinkedHashMap::new));
    Map<UUID, List<ServiceProcessReferenceView>> byProcess =
        references.stream()
            .collect(
                Collectors.groupingBy(
                    ServiceProcessReferenceView::processDefinitionId,
                    LinkedHashMap::new,
                    Collectors.toList()));
    return byProcess.values().stream()
        .map(
            processReferences -> {
              ServiceProcessReferenceView process = processReferences.get(0);
              Map<UUID, List<ServiceProcessReferenceView>> byTopic =
                  processReferences.stream()
                      .collect(
                          Collectors.groupingBy(
                              ServiceProcessReferenceView::topicId,
                              LinkedHashMap::new,
                              Collectors.toList()));
              List<ServiceTopicParticipationView> topicViews =
                  byTopic.entrySet().stream()
                      .map(
                          entry -> {
                            ServiceTopicPermissionView permission =
                                permissionByTopicId.get(entry.getKey());
                            List<ServiceTaskReferenceView> serviceTasks =
                                entry.getValue().stream()
                                    .map(
                                        reference ->
                                            new ServiceTaskReferenceView(
                                                reference.elementId(), reference.elementName()))
                                    .toList();
                            return new ServiceTopicParticipationView(
                                permission.id(),
                                permission.topicId(),
                                permission.topicName(),
                                serviceTasks,
                                permission.grantedAt(),
                                permission.grantedBy(),
                                workerCounts.get(permission.topicName()));
                          })
                      .toList();
              return new ServiceProcessParticipationView(
                  process.processDefinitionId(),
                  process.processKey(),
                  process.processName(),
                  process.processStatus(),
                  process.ownerTeamId(),
                  process.ownerTeamName(),
                  process.latestVersion(),
                  topicViews);
            })
        .toList();
  }

  @Override
  public List<ServiceLookupView> lookup(LookupServicesQuery query) {
    UUID environmentId = environments.resolve(query.environment());
    int limit = Math.max(1, Math.min(query.limit(), 50));
    String search = normalize(query.search());
    var page =
        repository.findAll(
            ServiceJpaSpecification.fromQuery(
                new ListServicesQuery(environmentId, 1, limit, search, null, null, null),
                clock.now().minus(heartbeatTimeout)),
            PageRequest.of(0, limit, Sort.by(Sort.Order.asc("displayName"), Sort.Order.asc("id"))));
    List<ServiceJpaEntity> entities = page.getContent();
    Map<UUID, Long> workerCounts =
        loadWorkerCounts(environmentId, entities.stream().map(ServiceJpaEntity::getId).toList());
    return entities.stream()
        .map(
            entity ->
                new ServiceLookupView(
                    entity.getId(),
                    entity.getName(),
                    entity.getDisplayName(),
                    entity.getStatus(),
                    resolveConnectionStatus(entity.getId(), workerCounts)))
        .toList();
  }

  @Override
  public boolean existsByEnvironmentAndServiceId(UUID environmentId, String serviceId) {
    Objects.requireNonNull(environmentId, "environmentId");
    String normalizedServiceId = normalize(serviceId);
    return normalizedServiceId != null
        && repository.existsByEnvironmentIdAndNameAndDeletedAtIsNull(
            environmentId, normalizedServiceId.toLowerCase());
  }

  private ServiceListItemView toListItem(ServiceJpaEntity entity, Map<UUID, Long> workerCounts) {
    String ownerTeamName =
        entity.getOwnerTeamId() == null
            ? null
            : teams
                .findSummary(entity.getOwnerTeamId())
                .map(summary -> summary.displayName())
                .orElse(null);
    return new ServiceListItemView(
        entity.getId(),
        entity.getName(),
        entity.getDisplayName(),
        entity.getOwnerTeamId(),
        ownerTeamName,
        entity.getCommunicationMode(),
        entity.getStatus(),
        entity.getLastHeartbeatAt(),
        resolveConnectionStatus(entity.getId(), workerCounts),
        workerCounts.get(entity.getId()));
  }

  private Map<UUID, Long> loadWorkerCounts(UUID environmentId, Collection<UUID> serviceIds) {
    try {
      return workers.countActiveWorkers(environmentId, serviceIds);
    } catch (RuntimeException exception) {
      return Map.of();
    }
  }

  private Map<String, Long> loadTopicWorkerCounts(
      UUID environmentId, UUID serviceId, Collection<String> topicNames) {
    try {
      return topicWorkers.countActiveWorkersByTopic(environmentId, serviceId, topicNames);
    } catch (RuntimeException exception) {
      return Map.of();
    }
  }

  /**
   * Suy ra connectionStatus từ worker registry thay vì từ {@code services.last_heartbeat_at}.
   *
   * <p>Định nghĩa:
   *
   * <ul>
   *   <li>{@code online} — Service có ít nhất 1 active worker trong registry;
   *   <li>{@code offline} — Service có 0 active worker;
   *   <li>{@code unknown} — Không tra cứu được registry (exception) hoặc map không chứa serviceId
   *       yêu cầu.
   * </ul>
   */
  private String resolveConnectionStatus(UUID serviceId, Map<UUID, Long> workerCounts) {
    Long count = workerCounts.get(serviceId);
    if (count == null) {
      return CONNECTION_UNKNOWN;
    }
    return count > 0 ? CONNECTION_ONLINE : CONNECTION_OFFLINE;
  }

  private ServiceView toView(Service service, Map<UUID, Long> workerCounts) {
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
        resolveConnectionStatus(service.id().value(), workerCounts),
        service.createdAt(),
        service.updatedAt());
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

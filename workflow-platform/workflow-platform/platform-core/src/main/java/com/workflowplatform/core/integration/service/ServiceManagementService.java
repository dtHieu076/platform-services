package com.workflowplatform.core.integration.service;

import com.workflowplatform.core.integration.dto.ServiceContracts.ListRecentFailuresRequest;
import com.workflowplatform.core.integration.dto.ServiceContracts.ListServicesRequest;
import com.workflowplatform.core.integration.dto.ServiceContracts.LookupServicesRequest;
import com.workflowplatform.core.integration.dto.ServiceContracts.RecentFailureItemResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.RegisterServiceRequest;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceAvailabilityResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceCredentialResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceDetailResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceHealthCheckResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceListItemResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceLiveStatsResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceLookupResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServicePageResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.UpdateServiceRequest;
import com.workflowplatform.core.integration.entity.ServiceEntity;
import com.workflowplatform.core.integration.entity.ServiceTopicPermissionEntity;
import com.workflowplatform.core.integration.entity.enums.CommunicationMode;
import com.workflowplatform.core.integration.entity.enums.ServiceStatus;
import com.workflowplatform.core.integration.integration.port.IncidentLiveStatsPort;
import com.workflowplatform.core.integration.integration.port.IntegrationAuditPort;
import com.workflowplatform.core.integration.integration.port.ServiceJobPort;
import com.workflowplatform.core.integration.integration.port.ServiceWorkerRegistryPort;
import com.workflowplatform.core.integration.integration.port.TeamLookupPort;
import com.workflowplatform.core.integration.integration.port.WorkerLiveStatsPort;
import com.workflowplatform.core.integration.mapper.ServiceMapper;
import com.workflowplatform.core.integration.repository.CredentialUsageStatsRepository;
import com.workflowplatform.core.integration.repository.ServiceCredentialRepository;
import com.workflowplatform.core.integration.repository.ServiceHealthCheckRepository;
import com.workflowplatform.core.integration.repository.ServiceRepository;
import com.workflowplatform.core.integration.repository.ServiceTopicPermissionRepository;
import com.workflowplatform.core.integration.repository.specification.ServiceSpecification;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher.OutboundWebhookMessage;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ServiceManagementService {
  private static final Pattern SERVICE_ID_PATTERN = Pattern.compile("^[a-z0-9_-]{3,64}$");
  private static final int DEFAULT_HEALTH_CHECK_LIMIT = 20;
  private final ServiceRepository services;
  private final ServiceCredentialRepository credentials;
  private final ServiceHealthCheckRepository healthChecks;
  private final ServiceTopicPermissionRepository topicPermissions;
  private final CredentialUsageStatsRepository credentialUsage;
  private final TeamLookupPort teams;
  private final ServiceJobPort serviceJobs;
  private final ServiceWorkerRegistryPort workers;
  private final WorkerLiveStatsPort workerLiveStats;
  private final IncidentLiveStatsPort incidentLiveStats;
  private final IntegrationAuditPort audit;
  private final ClockPort clock;
  private final OutboundWebhookPublisher outboundWebhookPublisher;

  // ============================================================
  // COMMAND — REGISTER / UPDATE / ACTIVATE / DEACTIVATE / DELETE
  // ============================================================
  public ServiceResponse register(
      UUID environmentId,
      RegisterServiceRequest request,
      UUID actorId,
      String ipAddress,
      String userAgent) {
    Objects.requireNonNull(request, "request");
    if (services.existsByEnvironmentIdAndNameAndDeletedAtIsNull(
        environmentId, request.serviceId())) {
      throw BusinessException.of(
          ErrorCode.SERVICE_ID_ALREADY_EXISTS, "Service ID đã tồn tại trong environment hiện tại");
    }
    if (request.ownerTeamId() == null || !teams.exists(request.ownerTeamId())) {
      throw BusinessException.of(
          ErrorCode.TEAM_NOT_FOUND, "Owner Team không tồn tại hoặc không còn hợp lệ");
    }
    CommunicationMode mode = CommunicationMode.from(request.communicationMode());
    var transport = request.transportConfiguration();
    var loadLimits = request.loadLimits();
    ServiceEntity entity =
        ServiceEntity.create(
            environmentId,
            request.serviceId(),
            request.displayName(),
            request.description(),
            request.ownerTeamId(),
            mode,
            transport == null ? null : transport.commandTopic(),
            transport == null ? null : transport.resultTopic(),
            loadLimits == null ? null : loadLimits.maxConcurrentTasks(),
            loadLimits == null ? null : loadLimits.maxTasksPerSecond(),
            actorId,
            clock.now());
    ServiceEntity saved = services.save(entity);
    Map<String, Object> details = new HashMap<>();
    details.put("id", saved.getId().toString());
    details.put("serviceId", saved.getName());
    details.put("displayName", saved.getDisplayName());
    details.put("ownerTeamId", saved.getOwnerTeamId().toString());
    details.put("lifecycleStatus", saved.getStatus());
    details.put("connectionStatus", saved.getConnectionStatus());
    details.put("communicationMode", saved.getCommunicationMode());
    details.put("maxConcurrentTasks", saved.getMaxConcurrentTasks());
    details.put("maxTasksPerSecond", saved.getMaxTasksPerSecond());
    if (mode == CommunicationMode.KAFKA) {
      details.put("kafkaCommandTopic", saved.getKafkaCommandTopic());
      details.put("kafkaResultTopic", saved.getKafkaResultTopic());
    }
    audit.serviceRegistered(
        actorId,
        saved.getId(),
        saved.getName(),
        saved.getDisplayName(),
        details,
        ipAddress,
        userAgent);
    tryPublish(environmentId, "service.registered", saved, actorId);
    return ServiceMapper.toResponse(saved);
  }

  public ServiceDetailResponse update(
      UUID environmentId, UUID serviceId, UpdateServiceRequest request, UUID actorId) {
    Objects.requireNonNull(request, "request");
    ServiceEntity entity = loadOrThrow(environmentId, serviceId);
    Map<String, Object> before = snapshot(entity);
    entity.update(
        request.displayName(),
        request.description(),
        request.ownerTeamId(),
        request.maxConcurrentTasks(),
        request.maxTasksPerSecond());
    ServiceEntity saved = services.save(entity);
    Map<String, Object> after = snapshot(saved);
    audit.serviceUpdated(actorId, saved.getId(), saved.getDisplayName(), before, after, null, null);
    return detail(environmentId, serviceId);
  }

  public ServiceDetailResponse activate(
      UUID environmentId, UUID serviceId, String reason, UUID actorId) {
    ServiceEntity entity = loadOrThrow(environmentId, serviceId);
    if (entity.statusEnum() == ServiceStatus.DELETED) {
      throw BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "SERVICE_DELETED");
    }
    entity.activate();
    ServiceEntity saved = services.save(entity);
    audit.serviceActivated(actorId, saved.getId(), saved.getDisplayName(), reason);
    tryPublish(environmentId, "service.activated", saved, actorId);
    return detail(environmentId, serviceId);
  }

  public ServiceDetailResponse deactivate(
      UUID environmentId, UUID serviceId, String reason, UUID actorId) {
    ServiceEntity entity = loadOrThrow(environmentId, serviceId);
    entity.deactivate();
    ServiceEntity saved = services.save(entity);
    audit.serviceDeactivated(actorId, saved.getId(), saved.getDisplayName(), reason);
    tryPublish(environmentId, "service.deactivated", saved, actorId);
    return detail(environmentId, serviceId);
  }

  public void delete(UUID environmentId, UUID serviceId, String reason, UUID actorId) {
    ServiceEntity entity = loadOrThrow(environmentId, serviceId);
    if (entity.statusEnum() == ServiceStatus.DELETED) {
      throw BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "SERVICE_ALREADY_DELETED");
    }
    entity.delete(clock.now());
    ServiceEntity saved = services.save(entity);
    audit.serviceDeleted(actorId, saved.getId(), saved.getName(), reason);
  }

  // ============================================================
  // QUERY — LIST / DETAIL / LOOKUP / AVAILABILITY / HEALTH / FAILURES
  // ============================================================
  @Transactional(readOnly = true)
  public ServicePageResponse list(UUID environmentId, ListServicesRequest request) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(request, "request");
    var pageRequest =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.asc("id")));
    Page<ServiceEntity> page =
        services.findAll(ServiceSpecification.fromRequest(environmentId, request), pageRequest);
    List<ServiceEntity> entities = page.getContent();
    Map<UUID, Long> workerCounts =
        loadWorkerCounts(environmentId, entities.stream().map(ServiceEntity::getId).toList());
    List<ServiceListItemResponse> items =
        entities.stream()
            .map(e ->
                ServiceMapper.toListItem(
                    e,
                    resolveOwnerTeamName(e.getOwnerTeamId()),
                    resolveConnectionStatus(e.getId(), workerCounts),
                    workerCounts.get(e.getId())))
            .toList();
    return new ServicePageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  @Transactional(readOnly = true)
  public ServiceDetailResponse detail(UUID environmentId, UUID serviceId) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(serviceId, "serviceId");
    ServiceEntity service = findServiceOrThrow(environmentId, serviceId);
    LocalDate sinceDate = LocalDate.now(ZoneOffset.UTC).minusDays(1);
    List<ServiceCredentialResponse> credentialViews =
        credentials.findByServiceIdOrderByIssuedAtDesc(serviceId).stream()
            .map(c ->
                ServiceMapper.toCredentialResponse(
                    c, credentialUsage.sumUseCountSince(c.getId(), sinceDate)))
            .toList();
    List<ServiceHealthCheckResponse> healthCheckViews =
        healthChecks
            .findByServiceIdOrderByCheckedAtDesc(
                serviceId, PageRequest.of(0, DEFAULT_HEALTH_CHECK_LIMIT))
            .stream()
            .map(ServiceMapper::toHealthCheckResponse)
            .toList();
    Instant since24h = clock.now().minus(Duration.ofHours(24));
    long inFlight = serviceJobs.countInFlightJobs(serviceId);
    long failed24h = serviceJobs.countFailedJobsSince(serviceId, since24h);
    return new ServiceDetailResponse(
        ServiceMapper.toResponse(service),
        credentialViews,
        List.of(),
        List.of(),
        healthCheckViews,
        inFlight,
        failed24h);
  }

  @Transactional(readOnly = true)
  public List<ServiceLookupResponse> lookup(UUID environmentId, LookupServicesRequest request) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(request, "request");
    int limit = request.safeLimit();
    String search = normalizeNullable(request.search());
    var spec =
        ServiceSpecification.fromRequest(
            environmentId, new ListServicesRequest(1, limit, search, null, null, null));
    var pageRequest =
        PageRequest.of(0, limit, Sort.by(Sort.Order.asc("displayName"), Sort.Order.asc("id")));
    List<ServiceEntity> entities = services.findAll(spec, pageRequest).getContent();
    Map<UUID, Long> workerCounts =
        loadWorkerCounts(environmentId, entities.stream().map(ServiceEntity::getId).toList());
    return entities.stream()
        .map(e -> ServiceMapper.toLookup(e, resolveConnectionStatus(e.getId(), workerCounts)))
        .toList();
  }

  @Transactional(readOnly = true)
  public ServiceAvailabilityResponse checkAvailability(UUID environmentId, String serviceId) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(serviceId, "serviceId");
    String normalized = serviceId.trim().toLowerCase();
    if (!SERVICE_ID_PATTERN.matcher(normalized).matches()) {
      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Service ID phải có từ 3 đến 64 ký tự và chỉ chứa chữ thường, số, dấu gạch dưới hoặc gạch"
              + " ngang");
    }
    boolean exists =
        services.existsByEnvironmentIdAndNameAndDeletedAtIsNull(environmentId, normalized);
    return exists
        ? ServiceAvailabilityResponse.alreadyExists(normalized)
        : ServiceAvailabilityResponse.available(normalized);
  }

  @Transactional(readOnly = true)
  public List<ServiceHealthCheckResponse> listHealthChecks(
      UUID environmentId, UUID serviceId, int limit) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(serviceId, "serviceId");
    findServiceOrThrow(environmentId, serviceId);
    int safeLimit = limit <= 0 ? DEFAULT_HEALTH_CHECK_LIMIT : Math.min(limit, 100);
    return healthChecks
        .findByServiceIdOrderByCheckedAtDesc(serviceId, PageRequest.of(0, safeLimit))
        .stream()
        .map(ServiceMapper::toHealthCheckResponse)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<RecentFailureItemResponse> recentFailures(
      UUID environmentId, UUID serviceId, ListRecentFailuresRequest request) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(serviceId, "serviceId");
    Objects.requireNonNull(request, "request");
    findServiceOrThrow(environmentId, serviceId);
    Instant since = clock.now().minus(Duration.ofHours(request.safeHours()));
    return serviceJobs.findRecentFailures(serviceId, since, request.safeLimit()).stream()
        .map(item ->
            new RecentFailureItemResponse(
                item.jobId(),
                item.zeebeJobKey(),
                item.topicName(),
                item.processInstanceId(),
                item.elementId(),
                item.elementName(),
                item.errorMessage(),
                item.completedAt()))
        .toList();
  }

  // ============================================================
  // LIVE STATS
  // ============================================================
  @Transactional(readOnly = true)
  public ServiceLiveStatsResponse liveStats(UUID environmentId, UUID serviceId) {
    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(serviceId, "serviceId");
    ServiceEntity service = findServiceOrThrow(environmentId, serviceId);
    Instant now = clock.now();
    Instant since60s = now.minusSeconds(60);
    Instant since1h = now.minusSeconds(3_600);
    Instant since24h = now.minusSeconds(86_400);
    List<ServiceTopicPermissionEntity> permissions =
        topicPermissions.findByServiceIdAndRevokedAtIsNull(serviceId);
    List<ServiceLiveStatsResponse.TopicRef> listenedTopicRefs =
        permissions.stream()
            .map(p -> new ServiceLiveStatsResponse.TopicRef(p.getTopicId(), p.getTopicName()))
            .toList();
    List<String> topicNames =
        permissions.stream()
            .map(ServiceTopicPermissionEntity::getTopicName)
            .filter(n -> n != null && !n.isBlank())
            .distinct()
            .toList();
    Map<String, Long> pendingByTopic =
        topicNames.isEmpty()
            ? Map.of()
            : toLongMap(serviceJobs.countPendingByTopicNames(environmentId, topicNames));
    long pendingJobs = pendingByTopic.values().stream().mapToLong(Long::longValue).sum();
    Instant oldestPendingCreatedAt =
        topicNames.isEmpty()
            ? null
            : serviceJobs.findOldestPendingCreatedAt(environmentId, topicNames);
    WorkerLiveStatsPort.LiveStats live = workerLiveStats.liveStats(serviceId.toString());
    int totalCapacity = live.core().totalCapacity();
    int totalInFlight = live.core().totalInFlight();
    int availableSlots = Math.max(0, totalCapacity - totalInFlight);
    ServiceLiveStatsResponse.CoreLiveStats core =
        new ServiceLiveStatsResponse.CoreLiveStats(
            live.core().workerOnlineCount(),
            live.core().workerRegisteredCount(),
            totalCapacity,
            totalInFlight,
            availableSlots,
            pendingJobs,
            oldestPendingCreatedAt);
    List<String> workerIds =
        live.workers().stream()
            .map(WorkerLiveStatsPort.WorkerStats::workerId)
            .filter(Objects::nonNull)
            .filter(id -> !id.isBlank())
            .distinct()
            .toList();
    Map<String, Instant> oldestActiveByWorker =
        workerIds.isEmpty()
            ? Map.of()
            : toInstantMap(
                serviceJobs.findOldestActiveByWorker(environmentId, serviceId, workerIds));
    Map<String, WorkerMetrics60s> metricsByWorker =
        workerIds.isEmpty()
            ? Map.of()
            : toWorkerMetricsMap(
                serviceJobs.aggregateWorkerMetricsSince(
                    environmentId, serviceId, workerIds, since60s));
    Map<String, IncidentLiveStatsPort.WorkerIncidentStats> incidentsByWorker =
        workerIds.isEmpty()
            ? Map.of()
            : incidentLiveStats.unresolvedByWorkers(environmentId, serviceId, workerIds);
    List<ServiceLiveStatsResponse.WorkerLiveStats> workerStats =
        live.workers().stream()
            .map(
                w -> toWorkerLiveStats(w, oldestActiveByWorker, metricsByWorker, incidentsByWorker))
            .toList();
    Map<String, Long> completed60sByTopic =
        topicNames.isEmpty()
            ? Map.of()
            : toLongMap(
                serviceJobs.countCompletedByTopicSince(environmentId, topicNames, since60s));
    Map<String, Long> failed60sByTopic =
        topicNames.isEmpty()
            ? Map.of()
            : toLongMap(serviceJobs.countFailedByTopicSince(environmentId, topicNames, since60s));
    Map<String, Double> avgDurationByTopic =
        topicNames.isEmpty()
            ? Map.of()
            : toDoubleMap(serviceJobs.avgDurationByTopicSince(environmentId, topicNames, since1h));
    Map<String, Integer> inFlightByTopicFromWorkers = new HashMap<>();
    for (WorkerLiveStatsPort.WorkerStats w : live.workers()) {
      w.inFlightByTopic()
          .forEach((topic, count) -> inFlightByTopicFromWorkers.merge(topic, count, Integer::sum));
    }
    List<ServiceLiveStatsResponse.TopicLiveStats> topicStats =
        permissions.stream()
            .map(p -> {
              String topicName = p.getTopicName();
              return new ServiceLiveStatsResponse.TopicLiveStats(
                  p.getTopicId(),
                  topicName,
                  inFlightByTopicFromWorkers.getOrDefault(topicName, 0),
                  pendingByTopic.getOrDefault(topicName, 0L),
                  completed60sByTopic.getOrDefault(topicName, 0L),
                  failed60sByTopic.getOrDefault(topicName, 0L),
                  avgDurationByTopic.get(topicName));
            })
            .toList();
    ServiceJobPort.ServiceJobSummaryProjection summary =
        serviceJobs.summary24hForService(environmentId, serviceId, since24h);
    long completed =
        summary == null || summary.getCompleted() == null ? 0L : summary.getCompleted();
    long failed = summary == null || summary.getFailed() == null ? 0L : summary.getFailed();
    Double averageDuration24h = summary == null ? null : summary.getAverageDurationMs();
    long totalFinished = completed + failed;
    double successRate = totalFinished == 0L ? 0.0 : (double) completed / totalFinished;
    return new ServiceLiveStatsResponse(
        now,
        new ServiceLiveStatsResponse.ServiceRef(
            service.getId(),
            service.getName(),
            service.getDisplayName(),
            service.getStatus(),
            listenedTopicRefs),
        core,
        workerStats,
        topicStats,
        new ServiceLiveStatsResponse.Summary24h(
            completed, failed, successRate, averageDuration24h));
  }

  // ============================================================
  // INTERNAL — MAPPING / HELPERS
  // ============================================================
  private ServiceLiveStatsResponse.WorkerLiveStats toWorkerLiveStats(
      WorkerLiveStatsPort.WorkerStats worker,
      Map<String, Instant> oldestActiveByWorker,
      Map<String, WorkerMetrics60s> metricsByWorker,
      Map<String, IncidentLiveStatsPort.WorkerIncidentStats> incidentsByWorker) {
    WorkerMetrics60s metrics =
        metricsByWorker.getOrDefault(worker.workerId(), WorkerMetrics60s.empty());
    IncidentLiveStatsPort.WorkerIncidentStats incidentStats =
        incidentsByWorker.get(worker.workerId());
    long unresolvedIncidentCount = incidentStats == null ? 0L : incidentStats.unresolvedCount();
    List<UUID> recentIncidentIds =
        incidentStats == null ? List.of() : incidentStats.recentIncidentIds();
    return new ServiceLiveStatsResponse.WorkerLiveStats(
        worker.workerId(),
        worker.maxJobs(),
        worker.inFlight(),
        worker.inFlightByTopic(),
        worker.listenedTopics(),
        worker.lastHeartbeat(),
        worker.version(),
        worker.zone(),
        worker.startedAt(),
        oldestActiveByWorker.get(worker.workerId()),
        metrics.completed(),
        metrics.failed(),
        metrics.avgDurationMs(),
        metrics.p95DurationMs(),
        unresolvedIncidentCount,
        recentIncidentIds);
  }

  private ServiceEntity loadOrThrow(UUID environmentId, UUID serviceId) {
    return services
        .findByIdAndEnvironmentId(serviceId, environmentId)
        .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
  }

  private ServiceEntity findServiceOrThrow(UUID environmentId, UUID serviceId) {
    return loadOrThrow(environmentId, serviceId);
  }

  private String resolveConnectionStatus(UUID serviceId, Map<UUID, Long> workerCounts) {
    Long count = workerCounts.get(serviceId);
    if (count == null) return "unknown";
    return count > 0 ? "online" : "offline";
  }

  private Map<UUID, Long> loadWorkerCounts(UUID environmentId, Collection<UUID> serviceIds) {
    try {
      return workers.countActiveWorkers(environmentId, serviceIds);
    } catch (RuntimeException ex) {
      return Map.of();
    }
  }

  private String resolveOwnerTeamName(UUID ownerTeamId) {
    if (ownerTeamId == null) return null;
    return teams.findSummary(ownerTeamId).map(TeamLookupPort.TeamSummary::displayName).orElse(null);
  }

  private Map<String, Object> snapshot(ServiceEntity entity) {
    Map<String, Object> map = new HashMap<>();
    map.put("displayName", entity.getDisplayName());
    map.put("description", entity.getDescription());
    map.put(
        "ownerTeamId", entity.getOwnerTeamId() == null ? null : entity.getOwnerTeamId().toString());
    map.put("maxConcurrentTasks", entity.getMaxConcurrentTasks());
    map.put("maxTasksPerSecond", entity.getMaxTasksPerSecond());
    return map;
  }

  private String normalizeNullable(String value) {
    if (value == null || value.isBlank()) return null;
    return value.trim();
  }

  // ============================================================
  // INTERNAL — MAP HELPERS
  // ============================================================
  private static Map<String, Long> toLongMap(List<Object[]> rows) {
    if (rows == null) return Map.of();
    Map<String, Long> result = new HashMap<>();
    for (Object[] row : rows) {
      if (row == null || row.length < 2 || row[0] == null) continue;
      result.put(String.valueOf(row[0]), toLong(row[1]));
    }
    return Map.copyOf(result);
  }

  private static Map<String, Double> toDoubleMap(List<Object[]> rows) {
    if (rows == null) return Map.of();
    Map<String, Double> result = new HashMap<>();
    for (Object[] row : rows) {
      if (row == null || row.length < 2 || row[0] == null) continue;
      Double v = toDouble(row[1]);
      if (v != null) result.put(String.valueOf(row[0]), v);
    }
    return Map.copyOf(result);
  }

  private static Map<String, Instant> toInstantMap(List<Object[]> rows) {
    if (rows == null) return Map.of();
    Map<String, Instant> result = new HashMap<>();
    for (Object[] row : rows) {
      if (row == null || row.length < 2 || row[0] == null || !(row[1] instanceof Instant instant))
        continue;
      result.put(String.valueOf(row[0]), instant);
    }
    return Map.copyOf(result);
  }

  private static Map<String, WorkerMetrics60s> toWorkerMetricsMap(List<Object[]> rows) {
    if (rows == null) return Map.of();
    Map<String, WorkerMetrics60s> result = new HashMap<>();
    for (Object[] row : rows) {
      if (row == null || row.length < 5 || row[0] == null) continue;
      result.put(
          String.valueOf(row[0]),
          new WorkerMetrics60s(
              toLong(row[1]), toLong(row[2]), toDouble(row[3]), toInteger(row[4])));
    }
    return Map.copyOf(result);
  }

  private static long toLong(Object value) {
    return value instanceof Number n ? n.longValue() : 0L;
  }

  private static Double toDouble(Object value) {
    return value instanceof Number n ? n.doubleValue() : null;
  }

  private static Integer toInteger(Object value) {
    return value instanceof Number n ? n.intValue() : null;
  }

  private record WorkerMetrics60s(
      long completed, long failed, Double avgDurationMs, Integer p95DurationMs) {
    private static WorkerMetrics60s empty() {
      return new WorkerMetrics60s(0L, 0L, null, null);
    }
  }

  private void tryPublish(
      UUID environmentId, String eventType, ServiceEntity service, UUID actorId) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(eventType, "eventType is required");
    Objects.requireNonNull(service, "service is required");
    Instant occurredAt = clock.now();
    UUID sourceEventId = createWebhookSourceEventId(service, eventType, actorId, occurredAt);
    OutboundWebhookMessage message =
        new OutboundWebhookMessage(
            sourceEventId,
            environmentId,
            eventType,
            "1.0",
            service.getId(),
            null,
            service.getOwnerTeamId(),
            service.getId().toString(),
            buildWebhookEventData(service, actorId),
            occurredAt);
    try {
      outboundWebhookPublisher.publish(message);
    } catch (RuntimeException exception) {
      log.warn(
          "outbound_webhook_publish_failed event={} serviceId={} sourceEventId={} error={}",
          eventType,
          service.getId(),
          sourceEventId,
          exception.getMessage());
    }
  }

  private UUID createWebhookSourceEventId(
      ServiceEntity service, String eventType, UUID actorId, Instant occurredAt) {
    String source =
        "service"
            + "|"
            + service.getId()
            + "|"
            + eventType
            + "|"
            + resolveServiceStatus(service)
            + "|"
            + Objects.toString(actorId, "system")
            + "|"
            + occurredAt;
    return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8));
  }

  private Map<String, Object> buildWebhookEventData(ServiceEntity service, UUID actorId) {
    Map<String, Object> data = new HashMap<>();
    putIfNotNull(data, "serviceId", service.getId());
    putIfNotBlank(data, "serviceName", service.getName());
    putIfNotBlank(data, "displayName", service.getDisplayName());
    putIfNotBlank(data, "description", service.getDescription());
    putIfNotNull(data, "status", resolveServiceStatus(service));
    putIfNotNull(data, "ownerTeamId", service.getOwnerTeamId());
    putIfNotNull(data, "communicationMode", service.getCommunicationMode());
    putIfNotBlank(data, "kafkaCommandTopic", service.getKafkaCommandTopic());
    putIfNotBlank(data, "kafkaResultTopic", service.getKafkaResultTopic());
    putIfNotNull(data, "maxConcurrentTasks", service.getMaxConcurrentTasks());
    putIfNotNull(data, "maxTasksPerSecond", service.getMaxTasksPerSecond());
    putIfNotNull(data, "actorId", actorId);
    return Map.copyOf(data);
  }

  private void putIfNotNull(Map<String, Object> target, String key, Object value) {
    if (value == null) {
      return;
    }
    if (value instanceof UUID uuid) {
      target.put(key, uuid.toString());
      return;
    }
    if (value instanceof Enum<?> enumValue) {
      target.put(key, enumValue.name());
      return;
    }
    target.put(key, value);
  }

  private void putIfNotBlank(Map<String, Object> target, String key, String value) {
    if (value == null || value.isBlank()) {
      return;
    }
    target.put(key, value.trim());
  }

  private String resolveServiceStatus(ServiceEntity service) {
    ServiceStatus status = service.statusEnum();
    return status == null ? "" : status.name();
  }
}

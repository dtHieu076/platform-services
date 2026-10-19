package com.workflowplatform.core.integration.service.impl;

import com.workflowplatform.core.integration.dto.request.ListRecentFailuresRequest;
import com.workflowplatform.core.integration.dto.request.ListServicesRequest;
import com.workflowplatform.core.integration.dto.request.LookupServicesRequest;
import com.workflowplatform.core.integration.dto.response.RecentFailureItemResponse;
import com.workflowplatform.core.integration.dto.response.ServiceAvailabilityResponse;
import com.workflowplatform.core.integration.dto.response.ServiceCredentialResponse;
import com.workflowplatform.core.integration.dto.response.ServiceDetailResponse;
import com.workflowplatform.core.integration.dto.response.ServiceHealthCheckResponse;
import com.workflowplatform.core.integration.dto.response.ServiceListItemResponse;
import com.workflowplatform.core.integration.dto.response.ServiceLiveStatsResponse;
import com.workflowplatform.core.integration.dto.response.ServiceLookupResponse;
import com.workflowplatform.core.integration.dto.response.ServicePageResponse;
import com.workflowplatform.core.integration.dto.response.ServiceResponse;
import com.workflowplatform.core.integration.entity.ServiceEntity;
import com.workflowplatform.core.integration.entity.ServiceTopicPermissionEntity;
import com.workflowplatform.core.integration.integration.IncidentLiveStatsPort;
import com.workflowplatform.core.integration.integration.ServiceJobLookupPort;
import com.workflowplatform.core.integration.integration.ServiceWorkerCountPort;
import com.workflowplatform.core.integration.integration.TeamLookupPort;
import com.workflowplatform.core.integration.integration.WorkerLiveStatsPort;
import com.workflowplatform.core.integration.mapper.ServiceMapper;
import com.workflowplatform.core.integration.repository.CredentialUsageStatsRepository;
import com.workflowplatform.core.integration.repository.ServiceCredentialRepository;
import com.workflowplatform.core.integration.repository.ServiceHealthCheckRepository;
import com.workflowplatform.core.integration.repository.ServiceRepository;
import com.workflowplatform.core.integration.repository.ServiceTopicPermissionRepository;
import com.workflowplatform.core.integration.repository.specification.ServiceSpecification;
import com.workflowplatform.core.integration.service.ServiceQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceQueryServiceImpl implements ServiceQueryService {

  private static final Pattern SERVICE_ID_PATTERN = Pattern.compile("^[a-z0-9_-]{3,64}$");
  private static final int DEFAULT_HEALTH_CHECK_LIMIT = 20;
  private final ServiceRepository services;
  private final ServiceCredentialRepository credentials;
  private final ServiceHealthCheckRepository healthChecks;
  private final ServiceJobLookupPort serviceJobs;
  private final CredentialUsageStatsRepository credentialUsage;
  private final TeamLookupPort teams;
  private final ServiceWorkerCountPort workers;
  private final IncidentLiveStatsPort incidentLiveStats;
  private final ServiceTopicPermissionRepository topicPermissions;
  private final WorkerLiveStatsPort workerLiveStats;
  private final ClockPort clock;

  @Value("${integration.service.heartbeat-timeout:60s}")
  private Duration heartbeatTimeout;

  // ============================================================
  // 1. LIST
  // ============================================================

  @Override
  public ServicePageResponse list(UUID environmentId, ListServicesRequest request) {

    Objects.requireNonNull(environmentId, "environmentId");

    Objects.requireNonNull(request, "request");

    var pageRequest =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.asc("id")));

    var specification = ServiceSpecification.fromRequest(environmentId, request);

    Page<ServiceEntity> page = services.findAll(specification, pageRequest);

    List<ServiceEntity> entities = page.getContent();

    Map<UUID, Long> workerCounts =
        loadWorkerCounts(environmentId, entities.stream().map(ServiceEntity::getId).toList());

    List<ServiceListItemResponse> items =
        entities.stream()
            .map(
                entity ->
                    ServiceMapper.toListItem(
                        entity,
                        resolveOwnerTeamName(entity.getOwnerTeamId()),
                        resolveConnectionStatus(entity.getId(), workerCounts),
                        workerCounts.get(entity.getId())))
            .toList();

    return new ServicePageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // 2. DETAIL
  // ============================================================

  @Override
  public ServiceDetailResponse detail(UUID environmentId, UUID serviceId) {

    Objects.requireNonNull(environmentId, "environmentId");

    Objects.requireNonNull(serviceId, "serviceId");

    ServiceEntity service = findServiceOrThrow(environmentId, serviceId);

    LocalDate sinceDate = LocalDate.now(ZoneOffset.UTC).minusDays(1);

    List<ServiceCredentialResponse> credentialViews =
        credentials.findByServiceIdOrderByIssuedAtDesc(serviceId).stream()
            .map(
                credential -> {
                  long count = credentialUsage.sumUseCountSince(credential.getId(), sinceDate);

                  return ServiceMapper.toCredentialResponse(credential, count);
                })
            .toList();

    List<ServiceHealthCheckResponse> healthCheckViews =
        healthChecks
            .findByServiceIdOrderByCheckedAtDesc(
                serviceId, PageRequest.of(0, DEFAULT_HEALTH_CHECK_LIMIT))
            .stream()
            .map(ServiceMapper::toHealthCheckResponse)
            .toList();

    ServiceResponse serviceResponse = ServiceMapper.toResponse(service);

    Instant since24h = clock.now().minus(Duration.ofHours(24));

    long inFlight = serviceJobs.countInFlightJobs(serviceId);

    long failed24h = serviceJobs.countFailedJobsSince(serviceId, since24h);

    return new ServiceDetailResponse(
        serviceResponse,
        credentialViews,
        List.of(),
        List.of(),
        healthCheckViews,
        inFlight,
        failed24h);
  }

  // ============================================================
  // 3. LOOKUP
  // ============================================================

  @Override
  public List<ServiceLookupResponse> lookup(UUID environmentId, LookupServicesRequest request) {

    Objects.requireNonNull(environmentId, "environmentId");

    Objects.requireNonNull(request, "request");

    int limit = request.safeLimit();

    String search = normalizeNullable(request.search());

    var specification =
        ServiceSpecification.fromRequest(
            environmentId, new ListServicesRequest(1, limit, search, null, null, null));

    var pageRequest =
        PageRequest.of(0, limit, Sort.by(Sort.Order.asc("displayName"), Sort.Order.asc("id")));

    List<ServiceEntity> entities = services.findAll(specification, pageRequest).getContent();

    Map<UUID, Long> workerCounts =
        loadWorkerCounts(environmentId, entities.stream().map(ServiceEntity::getId).toList());

    return entities.stream()
        .map(
            entity ->
                ServiceMapper.toLookup(
                    entity, resolveConnectionStatus(entity.getId(), workerCounts)))
        .toList();
  }

  // ============================================================
  // 4. CHECK AVAILABILITY
  // ============================================================

  @Override
  public ServiceAvailabilityResponse checkAvailability(UUID environmentId, String serviceId) {

    Objects.requireNonNull(environmentId, "environmentId");

    Objects.requireNonNull(serviceId, "serviceId");

    String normalized = serviceId.trim().toLowerCase();

    if (!SERVICE_ID_PATTERN.matcher(normalized).matches()) {

      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          "Service ID phải có từ 3 đến "
              + "64 ký tự và chỉ chứa chữ "
              + "thường, số, dấu gạch dưới "
              + "hoặc gạch ngang");
    }

    boolean exists =
        services.existsByEnvironmentIdAndNameAndDeletedAtIsNull(environmentId, normalized);

    return exists
        ? ServiceAvailabilityResponse.alreadyExists(normalized)
        : ServiceAvailabilityResponse.available(normalized);
  }

  // ============================================================
  // 5. LIST HEALTH CHECKS
  // ============================================================

  @Override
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

  // ============================================================
  // 6. RECENT FAILURES
  // ============================================================

  @Override
  public List<RecentFailureItemResponse> recentFailures(
      UUID environmentId, UUID serviceId, ListRecentFailuresRequest request) {

    Objects.requireNonNull(environmentId, "environmentId");

    Objects.requireNonNull(serviceId, "serviceId");

    Objects.requireNonNull(request, "request");

    findServiceOrThrow(environmentId, serviceId);

    Instant since = clock.now().minus(Duration.ofHours(request.safeHours()));

    return serviceJobs.findRecentFailures(serviceId, since, request.safeLimit()).stream()
        .map(
            item ->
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
  // 7. LIVE STATS
  // ============================================================

  @Override
  public ServiceLiveStatsResponse liveStats(UUID environmentId, UUID serviceId) {

    Objects.requireNonNull(environmentId, "environmentId");

    Objects.requireNonNull(serviceId, "serviceId");

    ServiceEntity service = findServiceOrThrow(environmentId, serviceId);

    Instant now = clock.now();

    Instant since60s = now.minusSeconds(60);

    Instant since1h = now.minusSeconds(3_600);

    Instant since24h = now.minusSeconds(86_400);

    /*
     * 1. Topics được cấp cho service.
     */
    List<ServiceTopicPermissionEntity> permissions =
        topicPermissions.findByServiceIdAndRevokedAtIsNull(serviceId);

    List<ServiceLiveStatsResponse.TopicRef> listenedTopicRefs =
        permissions.stream()
            .map(
                permission ->
                    new ServiceLiveStatsResponse.TopicRef(
                        permission.getTopicId(), permission.getTopicName()))
            .toList();

    List<String> topicNames =
        permissions.stream()
            .map(ServiceTopicPermissionEntity::getTopicName)
            .filter(topicName -> topicName != null && !topicName.isBlank())
            .distinct()
            .toList();

    /*
     * 2. Queue metrics của service.
     * Pending được xác định theo các topic mà service
     * đang được cấp quyền lắng nghe.
     */
    Map<String, Long> pendingByTopic =
        topicNames.isEmpty()
            ? Map.of()
            : toLongMap(serviceJobs.countPendingByTopicNames(environmentId, topicNames));

    long pendingJobs = pendingByTopic.values().stream().mapToLong(Long::longValue).sum();

    Instant oldestPendingCreatedAt =
        topicNames.isEmpty()
            ? null
            : serviceJobs.findOldestPendingCreatedAt(environmentId, topicNames);

    /*
     * 3. Runtime worker metrics.
     */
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
            .filter(workerId -> !workerId.isBlank())
            .distinct()
            .toList();

    /*
     * 4. Aggregate metrics theo worker.
     */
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
                worker ->
                    toWorkerLiveStats(
                        worker, oldestActiveByWorker, metricsByWorker, incidentsByWorker))
            .toList();

    /*
     * 5. Aggregate metrics theo topic.
     */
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

    for (WorkerLiveStatsPort.WorkerStats worker : live.workers()) {
      worker
          .inFlightByTopic()
          .forEach((topic, count) -> inFlightByTopicFromWorkers.merge(topic, count, Integer::sum));
    }

    List<ServiceLiveStatsResponse.TopicLiveStats> topicStats =
        permissions.stream()
            .map(
                permission -> {
                  String topicName = permission.getTopicName();

                  long pending = pendingByTopic.getOrDefault(topicName, 0L);

                  long completed60s = completed60sByTopic.getOrDefault(topicName, 0L);

                  long failed60s = failed60sByTopic.getOrDefault(topicName, 0L);

                  Double averageDuration = avgDurationByTopic.get(topicName);

                  int inFlight = inFlightByTopicFromWorkers.getOrDefault(topicName, 0);

                  return new ServiceLiveStatsResponse.TopicLiveStats(
                      permission.getTopicId(),
                      topicName,
                      inFlight,
                      pending,
                      completed60s,
                      failed60s,
                      averageDuration);
                })
            .toList();

    /*
     * 6. Summary 24 giờ.
     */
    ServiceJobLookupPort.ServiceJobSummaryProjection summary =
        serviceJobs.summary24hForService(environmentId, serviceId, since24h);

    long completed =
        summary == null || summary.getCompleted() == null ? 0L : summary.getCompleted();

    long failed = summary == null || summary.getFailed() == null ? 0L : summary.getFailed();

    Double averageDuration24h = summary == null ? null : summary.getAverageDurationMs();

    long totalFinished = completed + failed;

    double successRate = totalFinished == 0L ? 0.0 : (double) completed / totalFinished;

    ServiceLiveStatsResponse.Summary24h summary24h =
        new ServiceLiveStatsResponse.Summary24h(completed, failed, successRate, averageDuration24h);

    /*
     * 7. Compose response.
     */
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
        summary24h);
  }

  // ============================================================
  // PRIVATE — LIVE-STATS MAPPING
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

  // ============================================================
  // PRIVATE — SERVICE LOOKUP
  // ============================================================

  private ServiceEntity findServiceOrThrow(UUID environmentId, UUID serviceId) {

    return services
        .findByIdAndEnvironmentId(serviceId, environmentId)
        .orElseThrow(() -> BusinessException.of(ErrorCode.SERVICE_NOT_FOUND, "Service not found"));
  }

  // ============================================================
  // PRIVATE — CONNECTION STATUS
  // ============================================================

  /**
   * Suy ra connection status từ worker registry.
   *
   * <p>online: service có ít nhất một active worker. offline: service không có active worker.
   * unknown: không có dữ liệu tương ứng trong map.
   */
  private String resolveConnectionStatus(UUID serviceId, Map<UUID, Long> workerCounts) {

    Long count = workerCounts.get(serviceId);

    if (count == null) {
      return "unknown";
    }

    return count > 0 ? "online" : "offline";
  }

  // ============================================================
  // PRIVATE — BATCH LOOKUP
  // ============================================================

  private Map<UUID, Long> loadWorkerCounts(UUID environmentId, Collection<UUID> serviceIds) {

    try {
      return workers.countActiveWorkers(environmentId, serviceIds);
    } catch (RuntimeException exception) {
      return Map.of();
    }
  }

  private String resolveOwnerTeamName(UUID ownerTeamId) {

    if (ownerTeamId == null) {
      return null;
    }

    return teams.findSummary(ownerTeamId).map(summary -> summary.displayName()).orElse(null);
  }

  // ============================================================
  // PRIVATE — QUERY RESULT MAPPING
  // ============================================================

  private static Map<String, Long> toLongMap(List<Object[]> rows) {

    Map<String, Long> result = new HashMap<>();

    if (rows == null) {
      return Map.of();
    }

    for (Object[] row : rows) {
      if (row == null || row.length < 2 || row[0] == null) {
        continue;
      }

      result.put(String.valueOf(row[0]), toLong(row[1]));
    }

    return Map.copyOf(result);
  }

  private static Map<String, Double> toDoubleMap(List<Object[]> rows) {

    Map<String, Double> result = new HashMap<>();

    if (rows == null) {
      return Map.of();
    }

    for (Object[] row : rows) {
      if (row == null || row.length < 2 || row[0] == null) {
        continue;
      }

      Double value = toDouble(row[1]);

      if (value != null) {
        result.put(String.valueOf(row[0]), value);
      }
    }

    return Map.copyOf(result);
  }

  private static Map<String, Instant> toInstantMap(List<Object[]> rows) {

    Map<String, Instant> result = new HashMap<>();

    if (rows == null) {
      return Map.of();
    }

    for (Object[] row : rows) {
      if (row == null || row.length < 2 || row[0] == null || !(row[1] instanceof Instant instant)) {
        continue;
      }

      result.put(String.valueOf(row[0]), instant);
    }

    return Map.copyOf(result);
  }

  private static Map<String, WorkerMetrics60s> toWorkerMetricsMap(List<Object[]> rows) {

    Map<String, WorkerMetrics60s> result = new HashMap<>();

    if (rows == null) {
      return Map.of();
    }

    for (Object[] row : rows) {
      if (row == null || row.length < 5 || row[0] == null) {
        continue;
      }

      result.put(
          String.valueOf(row[0]),
          new WorkerMetrics60s(
              toLong(row[1]), toLong(row[2]), toDouble(row[3]), toInteger(row[4])));
    }

    return Map.copyOf(result);
  }

  private static long toLong(Object value) {

    return value instanceof Number number ? number.longValue() : 0L;
  }

  private static Double toDouble(Object value) {

    return value instanceof Number number ? number.doubleValue() : null;
  }

  private static Integer toInteger(Object value) {

    return value instanceof Number number ? number.intValue() : null;
  }

  private String normalizeNullable(String value) {

    if (value == null || value.isBlank()) {
      return null;
    }

    return value.trim();
  }

  private record WorkerMetrics60s(
      long completed, long failed, Double avgDurationMs, Integer p95DurationMs) {

    private static WorkerMetrics60s empty() {

      return new WorkerMetrics60s(0L, 0L, null, null);
    }
  }
}

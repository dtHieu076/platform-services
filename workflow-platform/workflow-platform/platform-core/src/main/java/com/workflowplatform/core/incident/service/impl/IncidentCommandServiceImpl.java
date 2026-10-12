package com.workflowplatform.core.incident.service.impl;

import com.workflowplatform.core.incident.dto.request.BulkRetryIncidentRequest;
import com.workflowplatform.core.incident.dto.request.ListIncidentsRequest;
import com.workflowplatform.core.incident.dto.request.ResolveIncidentRequest;
import com.workflowplatform.core.incident.dto.request.RetryIncidentRequest;
import com.workflowplatform.core.incident.dto.response.BulkRetryIncidentResponse;
import com.workflowplatform.core.incident.dto.response.ResolveIncidentResponse;
import com.workflowplatform.core.incident.dto.response.RetryIncidentResponse;
import com.workflowplatform.core.incident.entity.IncidentEntity;
import com.workflowplatform.core.incident.integration.BackgroundJobPort;
import com.workflowplatform.core.incident.integration.IncidentAuditPort;
import com.workflowplatform.core.incident.integration.JobRetryPort;
import com.workflowplatform.core.incident.integration.ProcessInstanceLookupPort;
import com.workflowplatform.core.incident.integration.ZeebeIncidentCommandPort;
import com.workflowplatform.core.incident.mapper.IncidentMapper;
import com.workflowplatform.core.incident.policy.IncidentBulkRetryPolicy;
import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.incident.service.IncidentCommandService;
import com.workflowplatform.core.incident.service.IncidentQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class IncidentCommandServiceImpl implements IncidentCommandService {

  private final IncidentRepository repo;
  private final IncidentQueryService queryService;

  private final JobRetryPort jobRetry;
  private final ZeebeIncidentCommandPort zeebe;
  private final IncidentAuditPort audit;
  private final BackgroundJobPort backgroundJobs;
  private final ProcessInstanceLookupPort processInstances;
  private final IncidentBulkRetryPolicy bulkRetryPolicy;
  private final ClockPort clock;

  // ============================================================
  // 1. RETRY
  // ============================================================

  @Override
  public RetryIncidentResponse retry(
      UUID environmentId, UUID incidentId, RetryIncidentRequest request, UUID actorId) {

    IncidentEntity incident = loadOrThrow(environmentId, incidentId);

    // Entity tự check state (throw nếu đã RESOLVED)
    incident.retry(clock.now());

    // Side effect: gọi Zeebe retry job nếu có
    if (incident.getJobId() != null) {
      jobRetry.retryJob(incident.getJobId(), request.note());
    }

    IncidentEntity saved = repo.save(incident);
    audit.record("incident.retry", saved.getId(), request.note(), actorId);

    return IncidentMapper.toRetryResponse(saved);
  }

  // ============================================================
  // 2. RESOLVE
  // ============================================================

  @Override
  public ResolveIncidentResponse resolve(
      UUID environmentId, UUID incidentId, ResolveIncidentRequest request, UUID actorId) {

    IncidentEntity incident = loadOrThrow(environmentId, incidentId);

    // Side effect: gọi Zeebe resolve nếu có
    if (incident.getZeebeIncidentKey() != null) {
      zeebe.resolveIncident(incident.getZeebeIncidentKey());
    }

    // Entity tự check state + validate reason
    incident.resolve(actorId, request.resolutionNote(), clock.now());

    IncidentEntity saved = repo.save(incident);
    audit.record("incident.resolve", saved.getId(), request.resolutionNote(), actorId);

    return IncidentMapper.toResolveResponse(saved);
  }

  // ============================================================
  // 3. BULK RETRY
  // ============================================================

  @Override
  public BulkRetryIncidentResponse bulkRetry(
      UUID environmentId, BulkRetryIncidentRequest request, UUID actorId) {

    // Build query từ request để đếm matched count
    ListIncidentsRequest listRequest =
        new ListIncidentsRequest(
            1,
            1,
            request.status(),
            request.processDefinitionId(),
            request.topicId(),
            request.incidentType(),
            request.createdAfter(),
            request.createdBefore(),
            "createdAt",
            "desc",
            null);

    int matched = queryService.countMatching(environmentId, listRequest);
    bulkRetryPolicy.validate(matched, request.note());

    if (bulkRetryPolicy.asyncRequired(matched)) {
      UUID jobId = backgroundJobs.enqueueBulkRetry(environmentId, request.note());
      return new BulkRetryIncidentResponse("async", matched, null, jobId);
    }

    return new BulkRetryIncidentResponse("sync", matched, 0, null);
  }

  // ============================================================
  // 4. EXECUTE BACKGROUND BULK RETRY (worker)
  // ============================================================

  @Override
  public void executeBackgroundBulkRetry(
      UUID environmentId, Map<String, Object> filters, List<UUID> scopeTeamIds) {
    // Code cũ là placeholder — giữ nguyên.
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private IncidentEntity loadOrThrow(UUID environmentId, UUID incidentId) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(incidentId, "incidentId is required");

    return repo.findById(incidentId)
        .filter(e -> processInstances.belongsToEnvironment(e.getProcessInstanceId(), environmentId))
        .orElseThrow(
            () -> BusinessException.of(ErrorCode.INCIDENT_NOT_FOUND, "Incident not found"));
  }
}

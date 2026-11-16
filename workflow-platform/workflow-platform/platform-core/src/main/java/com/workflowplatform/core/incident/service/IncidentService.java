package com.workflowplatform.core.incident.service;

import com.workflowplatform.core.incident.dto.IncidentContracts.BulkRetryIncidentRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.BulkRetryIncidentResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.IncidentCommentResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.IncidentDetailResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.IncidentListItemResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.IncidentLookupResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.IncidentPageResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.ListIncidentsRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.LookupIncidentsRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.RelatedJobResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.ResolveIncidentRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.ResolveIncidentResponse;
import com.workflowplatform.core.incident.dto.IncidentContracts.RetryIncidentRequest;
import com.workflowplatform.core.incident.dto.IncidentContracts.RetryIncidentResponse;
import com.workflowplatform.core.incident.entity.IncidentCommentEntity;
import com.workflowplatform.core.incident.entity.IncidentEntity;
import com.workflowplatform.core.incident.integration.port.IncidentAuditPort;
import com.workflowplatform.core.incident.integration.port.IncidentCommandPort;
import com.workflowplatform.core.incident.integration.port.IncidentLookupPort;
import com.workflowplatform.core.incident.mapper.IncidentMapper;
import com.workflowplatform.core.incident.repository.IncidentCommentRepository;
import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.incident.repository.specification.IncidentSpecification;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher.OutboundWebhookMessage;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class IncidentService {
  private static final int BULK_RETRY_ASYNC_THRESHOLD = 100;
  private final IncidentRepository incidents;
  private final IncidentCommentRepository comments;
  private final IncidentCommandPort commands;
  private final IncidentLookupPort lookups;
  private final IncidentAuditPort audit;
  private final ClockPort clock;
  private final OutboundWebhookPublisher outboundWebhookPublisher;

  // ============================================================
  // COMMAND — RETRY / RESOLVE / BULK
  // ============================================================
  public RetryIncidentResponse retry(
      UUID environmentId, UUID incidentId, RetryIncidentRequest request, UUID actorId) {
    IncidentEntity incident = loadOrThrow(environmentId, incidentId);
    // NOTE: Không save — state đến từ reducer khi Zeebe phát RESOLVED/RETRIES_UPDATED.
    incident.retry(clock.now());
    audit.record("incident.retry", incident.getId(), request.note(), actorId);
    tryPublish(environmentId, "incident.retried", incident, actorId);
    return IncidentMapper.toRetryResponse(incident);
  }

  public ResolveIncidentResponse resolve(
      UUID environmentId, UUID incidentId, ResolveIncidentRequest request, UUID actorId) {
    IncidentEntity incident = loadOrThrow(environmentId, incidentId);
    if (incident.getZeebeIncidentKey() != null) {
      commands.resolveIncident(incident.getZeebeIncidentKey());
    }
    incident.resolve(actorId, request.resolutionNote(), clock.now());
    // NOTE: Không save — state đến từ reducer.
    audit.record("incident.resolve", incident.getId(), request.resolutionNote(), actorId);
    tryPublish(environmentId, "incident.resolved", incident, actorId);
    return IncidentMapper.toResolveResponse(incident);
  }

  public BulkRetryIncidentResponse bulkRetry(
      UUID environmentId, BulkRetryIncidentRequest request, UUID actorId) {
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
    int matched = countMatching(environmentId, listRequest);
    if (matched > BULK_RETRY_ASYNC_THRESHOLD) {
      UUID jobId = commands.enqueueBulkRetry(environmentId, request.note());
      return new BulkRetryIncidentResponse("async", matched, null, jobId);
    }
    return new BulkRetryIncidentResponse("sync", matched, 0, null);
  }

  private void tryPublish(
      UUID environmentId, String eventType, IncidentEntity incident, UUID actorId) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(eventType, "eventType is required");
    Objects.requireNonNull(incident, "incident is required");
    Instant occurredAt = clock.now();
    UUID sourceEventId = createSourceEventId(incident, eventType, actorId, occurredAt);
    OutboundWebhookMessage message =
        new OutboundWebhookMessage(
            sourceEventId,
            environmentId,
            eventType,
            "1.0",
            incident.getId(),
            incident.getProcessDefinitionId(),
            null,
            resolveCorrelationKey(incident),
            buildWebhookEventData(incident, actorId),
            occurredAt);
    try {
      outboundWebhookPublisher.publish(message);
    } catch (RuntimeException exception) {
      log.warn(
          "outbound_webhook_publish_failed event={} incidentId={} sourceEventId={} error={}",
          eventType,
          incident.getId(),
          sourceEventId,
          exception.getMessage());
    }
  }

  private UUID createSourceEventId(
      IncidentEntity incident, String eventType, UUID actorId, Instant occurredAt) {
    String source =
        "incident"
            + "|"
            + incident.getId()
            + "|"
            + eventType
            + "|"
            + resolveStatus(incident)
            + "|"
            + Objects.toString(actorId, "system")
            + "|"
            + occurredAt;
    return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8));
  }

  private String resolveCorrelationKey(IncidentEntity incident) {
    if (incident.getProcessInstanceId() != null) {
      return incident.getProcessInstanceId().toString();
    }
    return incident.getId().toString();
  }

  private Map<String, Object> buildWebhookEventData(IncidentEntity incident, UUID actorId) {
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("incidentId", incident.getId());
    data.put("status", resolveStatus(incident));
    data.put("incidentType", resolveIncidentType(incident));
    data.put(
        "processInstanceId",
        incident.getProcessInstanceId() == null ? "" : incident.getProcessInstanceId().toString());
    data.put(
        "processDefinitionId",
        incident.getProcessDefinitionId() == null
            ? ""
            : incident.getProcessDefinitionId().toString());
    data.put("topicId", incident.getTopicId() == null ? "" : incident.getTopicId().toString());
    data.put(
        "zeebeIncidentKey",
        incident.getZeebeIncidentKey() == null ? "" : incident.getZeebeIncidentKey().toString());
    data.put(
        "zeebeJobKey",
        incident.getZeebeJobKey() == null ? "" : incident.getZeebeJobKey().toString());
    data.put(
        "resolvedBy", incident.getResolvedBy() == null ? "" : incident.getResolvedBy().toString());
    data.put("actorId", actorId == null ? "" : actorId.toString());
    return Map.copyOf(data);
  }

  private String resolveStatus(IncidentEntity incident) {
    return incident.getStatus() == null ? "" : incident.getStatus().toString();
  }

  private String resolveIncidentType(IncidentEntity incident) {
    return incident.getIncidentType() == null ? "" : incident.getIncidentType().toString();
  }

  /**
   * Worker method — được gọi từ BackgroundJob worker. Payload là Map tự do từ background job
   * record.
   */
  @Transactional
  public void executeBackgroundBulkRetry(
      UUID environmentId, Map<String, Object> filters, List<UUID> scopeTeamIds) {
    // Placeholder — giữ behavior cũ.
  }

  // ============================================================
  // QUERY — LIST / DETAIL / LOOKUP
  // ============================================================
  @Transactional(readOnly = true)
  public IncidentPageResponse list(UUID environmentId, ListIncidentsRequest request) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request is required");
    var pageable =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            buildSort(request.safeSortBy(), request.safeSortDir()));
    var page =
        request.lockedByServiceId() != null
            ? incidents.findByLockedByServiceId(request.lockedByServiceId(), pageable)
            : incidents.findAll(pageable);
    var items =
        page.stream()
            .filter(e ->
                lookups.processInstanceBelongsToEnvironment(
                    e.getProcessInstanceId(), environmentId))
            .map(this::toListItem)
            .toList();
    // Ghi chú: totalElements là tổng chưa filter env — giữ behavior cũ.
    return new IncidentPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  @Transactional(readOnly = true)
  public IncidentDetailResponse detail(UUID environmentId, UUID incidentId) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(incidentId, "incidentId is required");
    IncidentEntity incident = loadOrThrow(environmentId, incidentId);
    String topicName =
        incident.getTopicId() == null ? null : lookups.topicName(incident.getTopicId());
    String resolvedByName =
        incident.getResolvedBy() == null
            ? null
            : lookups.identityDisplayName(incident.getResolvedBy());
    RelatedJobResponse relatedJob =
        incident.getZeebeJobKey() == null
            ? null
            : lookups.relatedJobByZeebeKey(incident.getZeebeJobKey());
    List<IncidentCommentResponse> commentViews =
        comments.findByIncidentIdOrderByCreatedAtAsc(incidentId).stream()
            .map(this::toCommentView)
            .toList();
    return IncidentMapper.toDetail(
        incident,
        null, // processKey — không lookup được từ module này
        topicName,
        null, // elementName — không lookup
        resolvedByName,
        commentViews,
        relatedJob);
  }

  @Transactional(readOnly = true)
  public List<IncidentLookupResponse> lookup(UUID environmentId, LookupIncidentsRequest request) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request is required");
    int limit = request.safeLimit();
    return incidents.findAll(PageRequest.of(0, limit)).stream()
        .filter(e ->
            lookups.processInstanceBelongsToEnvironment(e.getProcessInstanceId(), environmentId))
        .map(IncidentMapper::toLookup)
        .toList();
  }

  /** Đếm số incident khớp filter — dùng cho bulk retry. Internal. */
  @Transactional(readOnly = true)
  public int countMatching(UUID environmentId, ListIncidentsRequest request) {
    var spec = IncidentSpecification.fromRequest(environmentId, request);
    return (int) incidents.count(spec);
  }

  // ============================================================
  // COMMENT
  // ============================================================
  @Transactional(readOnly = true)
  public List<IncidentCommentResponse> listComments(UUID environmentId, UUID incidentId) {
    requireIncidentExists(environmentId, incidentId);
    return comments.findByIncidentIdOrderByCreatedAtAsc(incidentId).stream()
        .map(this::toCommentView)
        .toList();
  }

  public IncidentCommentResponse addComment(
      UUID environmentId, UUID incidentId, String content, UUID actorId) {
    requireIncidentExists(environmentId, incidentId);
    IncidentCommentEntity saved =
        comments.save(IncidentCommentEntity.create(incidentId, content, actorId));
    return toCommentView(saved);
  }

  public void deleteComment(UUID environmentId, UUID incidentId, UUID commentId) {
    requireIncidentExists(environmentId, incidentId);
    comments.deleteById(commentId);
  }

  // ============================================================
  // INTERNAL
  // ============================================================
  private IncidentEntity loadOrThrow(UUID environmentId, UUID incidentId) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(incidentId, "incidentId is required");
    return incidents
        .findById(incidentId)
        .filter(e ->
            lookups.processInstanceBelongsToEnvironment(e.getProcessInstanceId(), environmentId))
        .orElseThrow(
            () -> BusinessException.of(ErrorCode.INCIDENT_NOT_FOUND, "Incident not found"));
  }

  private void requireIncidentExists(UUID environmentId, UUID incidentId) {
    // Delegates sang loadOrThrow — cùng logic, throw cùng error.
    loadOrThrow(environmentId, incidentId);
  }

  private IncidentListItemResponse toListItem(IncidentEntity entity) {
    String processName =
        entity.getProcessDefinitionId() == null
            ? null
            : lookups.processName(entity.getProcessDefinitionId());
    String topicName = entity.getTopicId() == null ? null : lookups.topicName(entity.getTopicId());
    String resolvedByName =
        entity.getResolvedBy() == null ? null : lookups.identityDisplayName(entity.getResolvedBy());
    return IncidentMapper.toListItem(entity, null, processName, topicName, null, resolvedByName);
  }

  private IncidentCommentResponse toCommentView(IncidentCommentEntity entity) {
    String createdByName = lookups.identityDisplayName(entity.getCreatedBy());
    return IncidentMapper.toComment(entity, createdByName);
  }

  private static Sort buildSort(String sortBy, String sortDir) {
    Sort.Direction direction =
        "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    return Sort.by(direction, sortBy);
  }
}

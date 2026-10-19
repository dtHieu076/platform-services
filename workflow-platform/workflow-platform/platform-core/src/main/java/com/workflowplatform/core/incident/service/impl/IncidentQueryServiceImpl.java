package com.workflowplatform.core.incident.service.impl;

import com.workflowplatform.core.incident.dto.request.ListIncidentsRequest;
import com.workflowplatform.core.incident.dto.request.LookupIncidentsRequest;
import com.workflowplatform.core.incident.dto.response.IncidentCommentResponse;
import com.workflowplatform.core.incident.dto.response.IncidentDetailResponse;
import com.workflowplatform.core.incident.dto.response.IncidentListItemResponse;
import com.workflowplatform.core.incident.dto.response.IncidentLookupResponse;
import com.workflowplatform.core.incident.dto.response.IncidentPageResponse;
import com.workflowplatform.core.incident.dto.response.RelatedJobResponse;
import com.workflowplatform.core.incident.entity.IncidentCommentEntity;
import com.workflowplatform.core.incident.entity.IncidentEntity;
import com.workflowplatform.core.incident.integration.IdentityLookupPort;
import com.workflowplatform.core.incident.integration.JobLookupPort;
import com.workflowplatform.core.incident.integration.ProcessDefinitionLookupPort;
import com.workflowplatform.core.incident.integration.ProcessInstanceLookupPort;
import com.workflowplatform.core.incident.integration.TopicLookupPort;
import com.workflowplatform.core.incident.mapper.IncidentMapper;
import com.workflowplatform.core.incident.repository.IncidentCommentRepository;
import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.incident.repository.specification.IncidentSpecification;
import com.workflowplatform.core.incident.service.IncidentQueryService;
import com.workflowplatform.core.job.repository.JobProjectionRepository;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class IncidentQueryServiceImpl implements IncidentQueryService {

  private final IncidentRepository repo;
  private final IncidentCommentRepository comments;
  private final JobProjectionRepository jobRepo;

  private final ProcessDefinitionLookupPort processDefinitions;
  private final TopicLookupPort topics;
  private final JobLookupPort jobs;
  private final IdentityLookupPort identities;
  private final ProcessInstanceLookupPort processInstances;

  // ============================================================
  // 1. LIST
  // ============================================================

  @Override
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
            ? repo.findByLockedByServiceId(request.lockedByServiceId(), pageable)
            : repo.findAll(pageable);

    var items =
        page.stream()
            .filter(
                e -> processInstances.belongsToEnvironment(e.getProcessInstanceId(), environmentId))
            .map(this::toListItem)
            .toList();

    // Ghi chú: page.getTotalElements() là tổng số không filter — khớp behavior cũ.
    return new IncidentPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // 2. DETAIL
  // ============================================================

  @Override
  public IncidentDetailResponse detail(UUID environmentId, UUID incidentId) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(incidentId, "incidentId is required");

    IncidentEntity incident =
        repo.findById(incidentId)
            .filter(
                e -> processInstances.belongsToEnvironment(e.getProcessInstanceId(), environmentId))
            .orElseThrow(
                () -> BusinessException.of(ErrorCode.INCIDENT_NOT_FOUND, "Incident not found"));

    String topicName =
        incident.getTopicId() == null ? null : topics.topicName(incident.getTopicId());

    String resolvedByName =
        incident.getResolvedBy() == null ? null : identities.displayName(incident.getResolvedBy());

    RelatedJobResponse relatedJob = null;
if (incident.getZeebeJobKey() != null) {
    // inject thêm JobProjectionRepository
    relatedJob = jobRepo.findByZeebeKey(incident.getZeebeJobKey())
        .map(j -> new RelatedJobResponse(null, j.getZeebeKey(), j.getTopicName(),
                                         j.getStatus(), j.getWorkerInstanceId()))
        .orElse(null);
}

    List<IncidentCommentResponse> commentViews =
        comments.findByIncidentIdOrderByCreatedAtAsc(incidentId).stream()
            .map(this::toCommentView)
            .toList();

    return IncidentMapper.toDetail(
        incident,
        null, // processKey — không lookup được từ module này (giữ null như cũ)
        topicName,
        null, // elementName — không lookup (giữ null)
        resolvedByName,
        commentViews,
        relatedJob);
  }

  // ============================================================
  // 3. LOOKUP
  // ============================================================

  @Override
  public List<IncidentLookupResponse> lookup(UUID environmentId, LookupIncidentsRequest request) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request is required");

    int limit = request.safeLimit();

    return repo.findAll(PageRequest.of(0, limit)).stream()
        .filter(e -> processInstances.belongsToEnvironment(e.getProcessInstanceId(), environmentId))
        .map(IncidentMapper::toLookup)
        .toList();
  }

  // ============================================================
  // 4. COUNT MATCHING
  // ============================================================

  @Override
  public int countMatching(UUID environmentId, ListIncidentsRequest request) {
    var spec = IncidentSpecification.fromRequest(environmentId, request);
    return (int) repo.count(spec);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private IncidentListItemResponse toListItem(IncidentEntity entity) {
    String processName =
        entity.getProcessDefinitionId() == null
            ? null
            : processDefinitions.processName(entity.getProcessDefinitionId());

    String topicName = entity.getTopicId() == null ? null : topics.topicName(entity.getTopicId());

    String resolvedByName =
        entity.getResolvedBy() == null ? null : identities.displayName(entity.getResolvedBy());

    return IncidentMapper.toListItem(entity, null, processName, topicName, null, resolvedByName);
  }

  private IncidentCommentResponse toCommentView(IncidentCommentEntity entity) {
    String createdByName = identities.displayName(entity.getCreatedBy());
    return IncidentMapper.toComment(entity, createdByName);
  }

  private Sort buildSort(String sortBy, String sortDir) {
    Sort.Direction direction =
        "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    return Sort.by(direction, sortBy);
  }
}

package com.workflowplatform.core.processdefinition.service.impl;

import com.workflowplatform.core.processdefinition.dto.request.ListProcessDefinitionsRequest;
import com.workflowplatform.core.processdefinition.dto.request.ListTagsMasterRequest;
import com.workflowplatform.core.processdefinition.dto.request.LookupProcessDefinitionsRequest;
import com.workflowplatform.core.processdefinition.dto.response.MigrationPreflightResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionDetailResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionLookupResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionPageResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionVersionResponse;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionVersionSummaryResponse;
import com.workflowplatform.core.processdefinition.dto.response.ReferencedTopicResponse;
import com.workflowplatform.core.processdefinition.dto.response.TagMasterResponse;
import com.workflowplatform.core.processdefinition.dto.response.VersionDiffResponse;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionVersionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessTagEntity;
import com.workflowplatform.core.processdefinition.entity.TagMasterEntity;
import com.workflowplatform.core.processdefinition.integration.BpmnDiffPort;
import com.workflowplatform.core.processdefinition.integration.ProcessInstanceCounterPort;
import com.workflowplatform.core.processdefinition.integration.TeamLookupPort;
import com.workflowplatform.core.processdefinition.integration.TopicCatalogPort;
import com.workflowplatform.core.processdefinition.mapper.ProcessDefinitionMapper;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionVersionRepository;
import com.workflowplatform.core.processdefinition.repository.ProcessTagRepository;
import com.workflowplatform.core.processdefinition.repository.TagMasterRepository;
import com.workflowplatform.core.processdefinition.repository.specification.ProcessDefinitionSpecification;
import com.workflowplatform.core.processdefinition.service.ProcessDefinitionQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProcessDefinitionQueryServiceImpl implements ProcessDefinitionQueryService {

  private final ProcessDefinitionRepository processDefinitionRepository;
  private final ProcessDefinitionVersionRepository versionRepository;
  private final ProcessTagRepository processTagRepository;
  private final TagMasterRepository tagMasterRepository;

  private final TeamLookupPort teamLookup;
  private final ProcessInstanceCounterPort counters;
  private final BpmnDiffPort bpmnDiff;
  private final TopicCatalogPort topicCatalog;

  // ============================================================
  // 1. LIST
  // ============================================================

  @Override
  public ProcessDefinitionPageResponse list(
      UUID environmentId, ListProcessDefinitionsRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId");
    Objects.requireNonNull(request, "request");
    Objects.requireNonNull(actor, "actor");

    Sort sort = buildSort(request.safeSortBy(), request.safeSortDir());
    PageRequest pageRequest = PageRequest.of(request.safePage() - 1, request.safePageSize(), sort);

    var spec = ProcessDefinitionSpecification.fromRequest(environmentId, request, actor);
    Page<ProcessDefinitionEntity> page = processDefinitionRepository.findAll(spec, pageRequest);

    List<ProcessDefinitionResponse> items =
        page.getContent().stream()
            .map(
                entity -> {
                  UUID id = entity.getId();
                  UUID ownerTeamId = entity.getOwnerTeamId();

                  String ownerTeamName =
                      ownerTeamId == null ? null : teamLookup.displayName(ownerTeamId);

                  List<String> tags = findTagNames(id);

                  long runningCount = counters.countRunningByDefinitionId(id);
                  long openIncidentCount = counters.countOpenIncidentsByDefinitionId(id);

                  return ProcessDefinitionMapper.toListItem(
                      entity, ownerTeamName, tags, runningCount, openIncidentCount);
                })
            .toList();

    return new ProcessDefinitionPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // 2. GET BY ID
  // ============================================================

  @Override
  public ProcessDefinitionDetailResponse getById(
      UUID processDefinitionId, UUID environmentId, ActorPrincipal actor) {

    ProcessDefinitionEntity entity =
        processDefinitionRepository
            .findByIdAndEnvironmentId(processDefinitionId, environmentId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.PROCESS_NOT_FOUND,
                        "Process definition not found with ID: " + processDefinitionId));

    // Scoped RBAC (BR-002)
    if (!actor.isPlatformAdmin() && entity.getOwnerTeamId() != null) {
      if (!actor.teamScopeIds().contains(entity.getOwnerTeamId())) {
        throw BusinessException.of(
            ErrorCode.ACCESS_DENIED,
            "Access denied: You do not have permission to view process definition "
                + "of this team.");
      }
    }

    return buildDetail(entity);
  }

  // ============================================================
  // 3. GET VERSION
  // ============================================================

  @Override
  public ProcessDefinitionVersionResponse getVersion(UUID processDefinitionId, int versionNumber) {
    ProcessDefinitionVersionEntity version =
        versionRepository
            .findByProcessDefinitionIdAndVersionNumber(processDefinitionId, versionNumber)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.VERSION_NOT_FOUND,
                        "Version "
                            + versionNumber
                            + " not found for process definition ID: "
                            + processDefinitionId));

    return ProcessDefinitionMapper.toVersion(version, null);
  }

  // ============================================================
  // 4. LOOKUP
  // ============================================================

  @Override
  public List<ProcessDefinitionLookupResponse> lookup(
      UUID environmentId, ActorPrincipal actor, LookupProcessDefinitionsRequest request) {

    int limit = request.safeLimit();
    PageRequest pageRequest = PageRequest.of(0, limit);

    return processDefinitionRepository.findAll(pageRequest).stream()
        .map(
            e ->
                ProcessDefinitionMapper.toLookup(
                    e,
                    e.getOwnerTeamId() == null ? null : teamLookup.displayName(e.getOwnerTeamId())))
        .toList();
  }

  // ============================================================
  // 5. TAGS MASTER
  // ============================================================

  @Override
  public List<TagMasterResponse> listTagsMaster(ListTagsMasterRequest request) {
    PageRequest pageRequest = PageRequest.of(0, request.safeLimit());
    return tagMasterRepository.findAll(pageRequest).stream()
        .map(ProcessDefinitionMapper::toTagMaster)
        .toList();
  }

  // ============================================================
  // 6. REFERENCED TOPICS
  // ============================================================

  @Override
  public List<ReferencedTopicResponse> listReferencedTopics(UUID processDefinitionId) {
    return topicCatalog.referencedTopics(processDefinitionId);
  }

  // ============================================================
  // 7. DIFF VERSIONS
  // ============================================================

  @Override
  public VersionDiffResponse diffVersions(
      UUID processDefinitionId, int fromVersion, int toVersion) {

    if (fromVersion == toVersion) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Versions must differ");
    }

    ProcessDefinitionVersionEntity from =
        versionRepository
            .findByProcessDefinitionIdAndVersionNumber(processDefinitionId, fromVersion)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.VERSION_NOT_FOUND, "Version " + fromVersion + " not found"));

    ProcessDefinitionVersionEntity to =
        versionRepository
            .findByProcessDefinitionIdAndVersionNumber(processDefinitionId, toVersion)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.VERSION_NOT_FOUND, "Version " + toVersion + " not found"));

    return bpmnDiff.diff(fromVersion, from.getBpmnContent(), toVersion, to.getBpmnContent());
  }

  // ============================================================
  // 8. MIGRATE PREFLIGHT
  // ============================================================

  @Override
  public MigrationPreflightResponse migratePreflight(UUID processDefinitionId, int targetVersion) {
    // Code cũ trả placeholder — chưa implement thật
    return new MigrationPreflightResponse(true, List.of(), List.of());
  }

  // ============================================================
  // PRIVATE — BUILD DETAIL
  // ============================================================

  private ProcessDefinitionDetailResponse buildDetail(ProcessDefinitionEntity entity) {
    UUID id = entity.getId();

    String ownerTeamName =
        entity.getOwnerTeamId() == null ? null : teamLookup.displayName(entity.getOwnerTeamId());

    List<String> tags = findTagNames(id);

    List<ProcessDefinitionVersionSummaryResponse> versions =
        versionRepository.findByProcessDefinitionIdOrderByVersionNumberDesc(id).stream()
            .map(v -> ProcessDefinitionMapper.toVersionSummary(v, null))
            .toList();

    var stats =
        new ProcessDefinitionDetailResponse.ProcessInstanceStats(
            counters.countRunningByDefinitionId(id),
            counters.countSuspendedByDefinitionId(id),
            counters.countOpenIncidentsByDefinitionId(id),
            counters.countCompletedByDefinitionId(id));

    return ProcessDefinitionMapper.toDetail(entity, ownerTeamName, tags, versions, stats);
  }

  // ============================================================
  // PRIVATE — TAG LOOKUP
  // ============================================================

  private List<String> findTagNames(UUID processDefinitionId) {
    return processTagRepository.findByProcessDefinitionId(processDefinitionId).stream()
        .map(ProcessTagEntity::getTagMasterId)
        .map(tagMasterRepository::findById)
        .filter(Optional::isPresent)
        .map(Optional::get)
        .map(TagMasterEntity::getName)
        .toList();
  }

  // ============================================================
  // PRIVATE — SORT
  // ============================================================

  private Sort buildSort(String sortBy, String sortDir) {
    Sort.Direction direction =
        "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    return Sort.by(direction, sortBy);
  }
}

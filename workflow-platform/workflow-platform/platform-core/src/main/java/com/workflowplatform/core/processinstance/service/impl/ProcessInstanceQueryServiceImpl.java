package com.workflowplatform.core.processinstance.service.impl;

import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import com.workflowplatform.core.identityaccess.user.repository.UserRepository;
import com.workflowplatform.core.incident.entity.IncidentEntity;
import com.workflowplatform.core.integration.entity.ServiceEntity;
import com.workflowplatform.core.integration.repository.ServiceRepository;
import com.workflowplatform.core.job.entity.JobProjectionEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.repository.ProcessDefinitionRepository;
import com.workflowplatform.core.processinstance.dto.request.GetProcessInstanceDetailRequest;
import com.workflowplatform.core.processinstance.dto.request.ListProcessInstancesRequest;
import com.workflowplatform.core.processinstance.dto.response.AdminActionItemResponse;
import com.workflowplatform.core.processinstance.dto.response.BpmnTargetElementResponse;
import com.workflowplatform.core.processinstance.dto.response.ElementHistoryResponse;
import com.workflowplatform.core.processinstance.dto.response.IncidentHistoryResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceDetailResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceElementResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceHistoryResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceIncidentResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceJobResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceListItemResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstancePageResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceSummaryResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceVariableResponse;
import com.workflowplatform.core.processinstance.dto.response.VariableHistoryResponse;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceElementEntity;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceTimelineEventEntity;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceVariableEntity;
import com.workflowplatform.core.processinstance.integration.adapter.BpmnTargetElementParserAdapter;
import com.workflowplatform.core.processinstance.integration.adapter.IncidentQueryAdapter;
import com.workflowplatform.core.processinstance.integration.adapter.JobQueryAdapter;
import com.workflowplatform.core.processinstance.integration.adapter.ProcessDefinitionBpmnAdapter;
import com.workflowplatform.core.processinstance.mapper.ProcessInstanceMapper;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceElementRepository;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceTimelineEventRepository;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceVariableRepository;
import com.workflowplatform.core.processinstance.repository.specification.ProcessInstanceSpecification;
import com.workflowplatform.core.processinstance.service.ProcessInstanceQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.worker.entity.Worker;
import com.workflowplatform.core.worker.repository.WorkerRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProcessInstanceQueryServiceImpl implements ProcessInstanceQueryService {

  private static final int ELEMENT_CAP = 1000;
  private static final List<String> JOB_HISTORY_STATUSES =
      List.of("pending", "locked", "completed", "failed", "incident", "cancelled");

  private final ProcessInstanceRepository repo;
  private final ProcessInstanceElementRepository elements;
  private final ProcessInstanceVariableRepository variables;

  // Cross-module repositories (temporary — sẽ thành adapter khi module khác refactor)
  private final ProcessDefinitionRepository processDefinitions;
  private final UserRepository users;
  private final ServiceRepository services;
  private final ProcessInstanceTimelineEventRepository timelineEvents;

  // Integration adapters (của chính module processinstance)
  private final JobQueryAdapter jobs;
  private final IncidentQueryAdapter incidents;
  private final ProcessDefinitionBpmnAdapter bpmn;
  private final BpmnTargetElementParserAdapter targetParser;

  private final WorkerRepository workerRegistry;

  // ============================================================
  // 1. LIST
  // ============================================================

  @Override
  public ProcessInstancePageResponse list(
      UUID environmentId, ListProcessInstancesRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request is required");
    Objects.requireNonNull(actor, "actor is required");

    Pageable pageable =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            buildSort(request.safeSortBy(), request.safeSortDir()));

    var spec = ProcessInstanceSpecification.fromRequest(environmentId, request, actor);
    Page<ProcessInstanceEntity> page = repo.findAll(spec, pageable);
    List<ProcessInstanceEntity> entities = page.getContent();

    Map<UUID, String> processNameById = batchProcessNames(entities);
    Map<UUID, String> userNameById = batchUserNames(entities);
    Map<UUID, String> serviceNameById = batchServiceNames(entities);

    List<ProcessInstanceListItemResponse> items =
        entities.stream()
            .map(
                e ->
                    ProcessInstanceMapper.toListItem(
                        e,
                        processNameById.get(e.getProcessDefinitionId()),
                        resolveStartedByName(e, userNameById, serviceNameById),
                        (int) incidents.countOpenIncidents(e.getId())))
            .toList();

    return ProcessInstanceMapper.toPage(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // 2. GET BY ID
  // ============================================================

  @Override
  public ProcessInstanceResponse getById(UUID environmentId, UUID instanceId) {
    ProcessInstanceEntity entity =
        repo.findByIdAndEnvironmentId(instanceId, environmentId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.INSTANCE_NOT_FOUND, "Process instance not found"));
    return ProcessInstanceMapper.toResponse(entity);
  }

  // ============================================================
  // 3. DETAIL
  // ============================================================

  @Override
  public ProcessInstanceDetailResponse detail(
      UUID environmentId,
      UUID instanceId,
      GetProcessInstanceDetailRequest request,
      ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(instanceId, "instanceId is required");
    Objects.requireNonNull(actor, "actor is required");

    ProcessInstanceEntity entity =
        repo.findByIdAndEnvironmentId(instanceId, environmentId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.INSTANCE_NOT_FOUND, "Process instance not found"));

    enforceScope(entity, actor.isPlatformAdmin(), actor.teamScopeIds());

    String processName = resolveProcessName(entity.getProcessDefinitionId());
    String startedByName = resolveStartedByName(entity);

    List<ProcessInstanceElementResponse> activeElements =
        request.includeActiveElementsOrDefault()
            ? elements
                .findByProcessInstanceIdAndState(
                    entity.getId(), ProcessInstanceElementEntity.STATE_ACTIVE)
                .stream()
                .map(ProcessInstanceMapper::toElementResponse)
                .toList()
            : List.of();

    List<ProcessInstanceVariableResponse> variableViews =
        request.includeVariablesOrDefault()
            ? variables.findByProcessInstanceId(entity.getId()).stream()
                .map(ProcessInstanceMapper::toVariableResponse)
                .toList()
            : List.of();

    List<ProcessInstanceJobResponse> jobViews = safeActiveJobs(entity.getId());
    List<ProcessInstanceIncidentResponse> incidentViews = safeOpenIncidents(entity.getId());

    return ProcessInstanceMapper.toDetail(
        entity, processName, startedByName, activeElements, variableViews, jobViews, incidentViews);
  }

  // ============================================================
  // 4. SUMMARY
  // ============================================================

  @Override
  public ProcessInstanceSummaryResponse summary(
      UUID environmentId, UUID instanceId, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(instanceId, "instanceId is required");
    Objects.requireNonNull(actor, "actor is required");

    ProcessInstanceEntity entity =
        repo.findByIdAndEnvironmentId(instanceId, environmentId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.INSTANCE_NOT_FOUND, "Process instance not found"));

    enforceScope(entity, actor.isPlatformAdmin(), actor.teamScopeIds());

    int activeCount = elements.findActiveByProcessInstanceId(entity.getId()).size();
    int incidentCount = (int) incidents.countOpenIncidents(entity.getId());

    return ProcessInstanceMapper.toSummary(entity, activeCount, incidentCount);
  }

  // ============================================================
  // 5. HISTORY
  // ============================================================

  @Override
  public ProcessInstanceHistoryResponse history(
      UUID environmentId, UUID instanceId, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(instanceId, "instanceId is required");
    Objects.requireNonNull(actor, "actor is required");

    ProcessInstanceEntity instance =
        repo.findByIdAndEnvironmentId(instanceId, environmentId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.INSTANCE_NOT_FOUND, "Process instance not found"));

    enforceScope(instance, actor.isPlatformAdmin(), actor.teamScopeIds());

    List<ProcessInstanceElementEntity> allElements =
        elements.findByProcessInstanceIdOrderByActivatedAtAsc(instance.getId());
    boolean truncated = allElements.size() > ELEMENT_CAP;
    List<ProcessInstanceElementEntity> elementEntities =
        truncated ? allElements.subList(0, ELEMENT_CAP) : allElements;

    Set<Long> elementKeys =
        elementEntities.stream()
            .map(ProcessInstanceElementEntity::getElementInstanceKey)
            .collect(Collectors.toSet());

    Map<Long, JobProjectionEntity> jobByElementKey = loadJobsByElementKey(instance.getId());

    List<ProcessInstanceVariableEntity> allVariables =
        variables.findByProcessInstanceId(instance.getId());
    Long rootScopeKey = instance.getZeebeProcessInstanceKey();

    // Output = variables scope vào từng element cụ thể (loại root scope ra).
    Map<Long, List<ProcessInstanceVariableEntity>> varsByScope =
        allVariables.stream()
            .filter(v -> v.getScopeElementInstanceKey() != null)
            .filter(v -> !v.getScopeElementInstanceKey().equals(rootScopeKey))
            .collect(
                Collectors.groupingBy(
                    ProcessInstanceVariableEntity::getScopeElementInstanceKey,
                    LinkedHashMap::new,
                    Collectors.toList()));

    // Input = root-scope variables (scope = null HOẶC scope = process instance key).
    List<ProcessInstanceVariableEntity> rootVariables =
        allVariables.stream()
            .filter(
                v ->
                    v.getScopeElementInstanceKey() == null
                        || v.getScopeElementInstanceKey().equals(rootScopeKey))
            .toList();

    Map<Long, List<IncidentEntity>> incidentsByElement =
        loadIncidentsByElement(instance.getId(), elementKeys);

    Set<String> workerInstanceIds =
        jobByElementKey.values().stream()
            .map(JobProjectionEntity::getWorkerInstanceId)
            .filter(Objects::nonNull)
            .filter(id -> !id.isBlank())
            .collect(Collectors.toSet());

    Map<String, String> workerVersionById =
        workerInstanceIds.isEmpty()
            ? Map.of()
            : workerRegistry.findActiveWorkers().stream()
                .filter(w -> workerInstanceIds.contains(w.workerId()))
                .collect(
                    Collectors.toMap(
                        Worker::workerId, w -> extractWorkerVersion(w.metadata()), (a, b) -> a));

    List<ElementHistoryResponse> elementHistory = new ArrayList<>(elementEntities.size());
    Map<String, Object> initialVars =
        instance.getVariables() == null ? Map.of() : instance.getVariables();

    for (ProcessInstanceElementEntity e : elementEntities) {
      Long key = e.getElementInstanceKey();
      JobProjectionEntity relatedJob = jobByElementKey.get(key);
      Instant activatedAt = e.getActivatedAt();
      Instant completedAt = e.getCompletedAt();

      // Input: initial vars + root-scope projection vars với updatedAt TRƯỚC element.
      Map<String, Object> inputVars =
          collectInputVariables(rootVariables, initialVars, activatedAt);

      // Output primary: vars scoped rõ ràng vào element này (nếu BPMN có ioMapping).
      Map<String, Object> scopedOutput =
          collectOutputVariables(varsByScope.getOrDefault(key, List.of()));

      Map<String, Object> timeWindowOutput =
          collectOutputVariablesInWindow(rootVariables, activatedAt, completedAt);

      // Scoped output ưu tiên (nếu có) vì chính xác hơn.
      Map<String, Object> outputVars = new LinkedHashMap<>();
      outputVars.putAll(timeWindowOutput);
      outputVars.putAll(scopedOutput);

      List<IncidentEntity> relatedIncidents = incidentsByElement.getOrDefault(key, List.of());
      List<UUID> relatedIncidentIds = relatedIncidents.stream().map(IncidentEntity::getId).toList();
      Long durationMs = computeDurationMs(e);
      String assigneeServiceName = relatedJob == null ? null : relatedJob.getLockedByServiceName();
      UUID workerServiceId = relatedJob == null ? null : relatedJob.getLockedByServiceId();
      String workerInstanceId = relatedJob == null ? null : relatedJob.getWorkerInstanceId();
      String workerVersion =
          workerInstanceId == null ? null : workerVersionById.get(workerInstanceId);

      elementHistory.add(
          ProcessInstanceMapper.toElementHistory(
              e,
              relatedJob,
              assigneeServiceName,
              inputVars,
              outputVars,
              relatedIncidentIds,
              durationMs,
              workerServiceId,
              workerVersion));
    }

    // ---- variableHistory ----
    List<VariableHistoryResponse> variableHistory =
        buildVariableHistory(instance, allVariables, elementEntities);

    List<IncidentHistoryResponse> incidentHistory =
        elementKeys.isEmpty()
            ? List.of()
            : incidents
                .findByProcessInstanceIdAndElementInstanceKeyIn(instance.getId(), elementKeys)
                .stream()
                .map(i -> ProcessInstanceMapper.toIncidentHistoryResponse(i, null))
                .toList();

    List<AdminActionItemResponse> adminActions = buildAdminActions(instance.getId());

    return ProcessInstanceMapper.toHistory(
        instance, elementHistory, variableHistory, incidentHistory, adminActions, truncated);
  }

  // ============================================================
  // 6. TARGET ELEMENTS
  // ============================================================

  @Override
  public List<BpmnTargetElementResponse> targetElements(UUID environmentId, UUID instanceId) {
    return targetParser.parseTargets(bpmn.getBpmnXml(instanceId, 1));
  }

  @Override
  public String streamBpmn(UUID environmentId, UUID instanceId, ActorPrincipal actor) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(instanceId, "instanceId is required");
    Objects.requireNonNull(actor, "actor is required");

    ProcessInstanceEntity instance =
        repo.findByIdAndEnvironmentId(instanceId, environmentId)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.INSTANCE_NOT_FOUND, "Process instance not found"));

    if (!actor.isPlatformAdmin()
        && (actor.teamScopeIds().isEmpty() || instance.getProcessDefinitionId() == null)) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Access denied");
    }

    String xml = bpmn.getBpmnXml(instance.getProcessDefinitionId(), instance.getProcessVersion());

    if (xml == null || xml.isBlank()) {
      throw BusinessException.of(
          ErrorCode.PROCESS_NOT_FOUND, "BPMN content is not available for this instance version");
    }
    return xml;
  }

  // ============================================================
  // VARIABLE HISTORY FROM TIMELINE
  // ============================================================

  private List<VariableHistoryResponse> buildVariableHistory(
      ProcessInstanceEntity instance,
      List<ProcessInstanceVariableEntity> currentVars,
      List<ProcessInstanceElementEntity> elementEntities) {

    UUID instanceId = instance.getId();
    Instant instanceStartTime = instance.getStartTime();
    Map<String, Object> initialVars =
        instance.getVariables() == null ? Map.of() : instance.getVariables();

    List<ProcessInstanceTimelineEventEntity> events =
        timelineEvents.findByProcessInstanceIdAndEventTypeInOrderByOccurredAtAsc(
            instanceId, List.of("VARIABLE_UPDATED", "VARIABLE_OVERRIDDEN"));

    // Group theo tên biến, giữ thứ tự thời gian
    Map<String, List<ProcessInstanceTimelineEventEntity>> byVarName = new LinkedHashMap<>();
    for (var e : events) {
      String name = extractVariableName(e);
      if (name != null) {
        byVarName.computeIfAbsent(name, k -> new ArrayList<>()).add(e);
      }
    }

    List<VariableHistoryResponse> result = new ArrayList<>();
    Set<String> covered = new HashSet<>();

    for (var entry : byVarName.entrySet()) {
      String varName = entry.getKey();
      covered.add(varName);
      Object prevValue = initialVars.get(varName);

      for (ProcessInstanceTimelineEventEntity event : entry.getValue()) {
        Map<String, Object> emitted = event.getVariablesEmitted();
        Map<String, Object> received = event.getVariablesReceived();

        Object newValue = emitted != null ? emitted.get(varName) : null;
        Object oldValue =
            received != null && received.containsKey(varName)
                ? received.get(varName)
                : prevValue; // fallback: giá trị event trước

        String changedBy = event.getActorId() != null ? event.getActorId().toString() : null;

        String reason = null;
        if (event.getMetadata() != null
            && event.getMetadata().get("reason") instanceof String s
            && !s.isBlank()) {
          reason = s;
        }

        result.add(
            new VariableHistoryResponse(
                varName,
                unwrapZeebeValue(oldValue),
                unwrapZeebeValue(newValue),
                reason,
                changedBy,
                event.getOccurredAt(),
                event.getElementInstanceKey(),
                resolveEventSourceElementId(event, instanceId, elementEntities)));

        prevValue = newValue;
      }
    }

    // Fallback cho biến có trong projection nhưng chưa có event (vd: initial variables)
    for (ProcessInstanceVariableEntity v : currentVars) {
      if (!covered.contains(v.getVariableName())) {
        result.add(
            new VariableHistoryResponse(
                v.getVariableName(),
                null,
                unwrapZeebeValue(v.getValue()),
                null,
                null,
                v.getUpdatedAt(),
                v.getScopeElementInstanceKey(),
                findSourceElementId(v.getScopeElementInstanceKey(), elementEntities)));
      }
    }

    for (var e : initialVars.entrySet()) {
      if (!covered.contains(e.getKey())) {
        covered.add(e.getKey());
        result.add(
            new VariableHistoryResponse(
                e.getKey(),
                null,
                unwrapZeebeValue(e.getValue()),
                "Initial variable",
                null,
                instanceStartTime,
                null,
                null));
      }
    }

    result.sort(
        Comparator.comparing(
            VariableHistoryResponse::changedAt, Comparator.nullsLast(Comparator.naturalOrder())));
    return result;
  }

  private String resolveEventSourceElementId(
      ProcessInstanceTimelineEventEntity event,
      UUID instanceId,
      List<ProcessInstanceElementEntity> elementEntities) {

    Long scope = event.getElementInstanceKey();

    // scope là element key → tra trực tiếp
    if (scope != null) {
      String byKey =
          elementEntities.stream()
              .filter(e -> scope.equals(e.getElementInstanceKey()))
              .map(ProcessInstanceElementEntity::getElementId)
              .findFirst()
              .orElse(null);
      if (byKey != null) return byKey;
      // scope = PI key (root-scope) → rơi xuống infer by time
    }

    Instant t = event.getOccurredAt();
    if (t == null) return null;
    return elementEntities.stream()
        .filter(
            e ->
                e.getActivatedAt() != null
                    && e.getCompletedAt() != null
                    && t.isAfter(e.getActivatedAt())
                    && !t.isAfter(e.getCompletedAt()))
        .map(ProcessInstanceElementEntity::getElementId)
        .findFirst()
        .orElse(null);
  }

  private String extractVariableName(ProcessInstanceTimelineEventEntity e) {
    if (e.getMetadata() != null
        && e.getMetadata().get("variableName") instanceof String s
        && !s.isBlank()) {
      return s;
    }
    if (e.getVariablesEmitted() != null && !e.getVariablesEmitted().isEmpty()) {
      return e.getVariablesEmitted().keySet().iterator().next();
    }
    if (e.getVariablesReceived() != null && !e.getVariablesReceived().isEmpty()) {
      return e.getVariablesReceived().keySet().iterator().next();
    }
    return null;
  }

  // ============================================================
  // ADMIN ACTIONS FROM TIMELINE
  // ============================================================

  private List<AdminActionItemResponse> buildAdminActions(UUID instanceId) {
    List<ProcessInstanceTimelineEventEntity> events =
        timelineEvents.findByProcessInstanceIdAndEventTypeInOrderByOccurredAtAsc(
            instanceId,
            List.of(
                "INSTANCE_SUSPENDED",
                "INSTANCE_RESUMED",
                "INSTANCE_TERMINATED",
                "TOKEN_MOVED",
                "VARIABLE_OVERRIDDEN"));

    if (events.isEmpty()) return List.of();

    Set<UUID> actorIds =
        events.stream()
            .map(ProcessInstanceTimelineEventEntity::getActorId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());

    Map<UUID, String> actorNameById =
        actorIds.isEmpty()
            ? Map.of()
            : users.findAllById(actorIds).stream()
                .collect(
                    Collectors.toMap(UserEntity::getId, UserEntity::getDisplayName, (a, b) -> a));

    return events.stream()
        .map(
            e -> {
              String performedBy =
                  e.getActorId() != null
                      ? actorNameById.getOrDefault(e.getActorId(), e.getActorId().toString())
                      : null;
              String reason =
                  e.getMetadata() != null
                          && e.getMetadata().get("reason") instanceof String s
                          && !s.isBlank()
                      ? s
                      : null;
              return new AdminActionItemResponse(
                  e.getEventType(), describeAdminAction(e), performedBy, e.getOccurredAt(), reason);
            })
        .toList();
  }

  private String describeAdminAction(ProcessInstanceTimelineEventEntity e) {
    Map<String, Object> meta = e.getMetadata() == null ? Map.of() : e.getMetadata();
    return switch (e.getEventType()) {
      case "INSTANCE_SUSPENDED" -> "Instance suspended";
      case "INSTANCE_RESUMED" -> "Instance resumed";
      case "INSTANCE_TERMINATED" ->
          "Instance terminated" + (meta.get("reason") instanceof String r ? ": " + r : "");
      case "TOKEN_MOVED" ->
          "Token moved from "
              + meta.getOrDefault("fromElementId", "?")
              + " to "
              + meta.getOrDefault("toElementId", "?");
      case "VARIABLE_OVERRIDDEN" ->
          "Variable overridden: " + meta.getOrDefault("variableName", "<unknown>");
      default -> e.getEventType();
    };
  }

  // ============================================================
  // PRIVATE — SORT
  // ============================================================

  private Sort buildSort(String sortBy, String sortDir) {
    String property =
        switch (sortBy == null ? "" : sortBy) {
          case "endTime", "status", "processKey", "businessKey" -> sortBy;
          default -> "startTime";
        };
    Sort.Direction direction =
        "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    return Sort.by(direction, property).and(Sort.by(Sort.Direction.ASC, "id"));
  }

  // ============================================================
  // PRIVATE — BATCH NAME LOOKUP
  // ============================================================

  private Map<UUID, String> batchProcessNames(List<ProcessInstanceEntity> entities) {
    Set<UUID> ids =
        entities.stream()
            .map(ProcessInstanceEntity::getProcessDefinitionId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    if (ids.isEmpty()) {
      return Map.of();
    }
    return processDefinitions.findAllById(ids).stream()
        .collect(
            Collectors.toMap(
                ProcessDefinitionEntity::getId, ProcessDefinitionEntity::getName, (a, b) -> a));
  }

  private Map<UUID, String> batchUserNames(List<ProcessInstanceEntity> entities) {
    Set<UUID> ids =
        entities.stream()
            .filter(e -> "user".equalsIgnoreCase(e.getStartedByType()))
            .map(ProcessInstanceEntity::getStartedByUserId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    if (ids.isEmpty()) {
      return Map.of();
    }
    return users.findAllById(ids).stream()
        .collect(Collectors.toMap(UserEntity::getId, UserEntity::getDisplayName, (a, b) -> a));
  }

  private Map<UUID, String> batchServiceNames(List<ProcessInstanceEntity> entities) {
    Set<UUID> ids =
        entities.stream()
            .filter(e -> "service".equalsIgnoreCase(e.getStartedByType()))
            .map(ProcessInstanceEntity::getStartedByServiceId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    if (ids.isEmpty()) {
      return Map.of();
    }
    return services.findAllById(ids).stream()
        .collect(Collectors.toMap(ServiceEntity::getId, ServiceEntity::getName, (a, b) -> a));
  }

  private String resolveStartedByName(
      ProcessInstanceEntity e, Map<UUID, String> userNameById, Map<UUID, String> serviceNameById) {

    String type = e.getStartedByType();
    if ("user".equalsIgnoreCase(type)) {
      return userNameById.get(e.getStartedByUserId());
    }
    if ("service".equalsIgnoreCase(type)) {
      return serviceNameById.get(e.getStartedByServiceId());
    }
    return null;
  }

  private String resolveStartedByName(ProcessInstanceEntity e) {
    String type = e.getStartedByType();
    if ("user".equalsIgnoreCase(type) && e.getStartedByUserId() != null) {
      return users.findById(e.getStartedByUserId()).map(UserEntity::getDisplayName).orElse(null);
    }
    if ("service".equalsIgnoreCase(type) && e.getStartedByServiceId() != null) {
      return services.findById(e.getStartedByServiceId()).map(ServiceEntity::getName).orElse(null);
    }
    return null;
  }

  private String resolveProcessName(UUID processDefinitionId) {
    if (processDefinitionId == null) {
      return null;
    }
    return processDefinitions
        .findById(processDefinitionId)
        .map(ProcessDefinitionEntity::getName)
        .orElse(null);
  }

  // ============================================================
  // PRIVATE — SCOPE
  // ============================================================

  private void enforceScope(
      ProcessInstanceEntity instance, boolean isPlatformAdmin, Set<UUID> scopeTeamIds) {

    if (isPlatformAdmin) {
      return;
    }
    if (scopeTeamIds == null
        || scopeTeamIds.isEmpty()
        || instance.getProcessDefinitionId() == null) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Access denied");
    }
    UUID ownerTeamId =
        processDefinitions
            .findById(instance.getProcessDefinitionId())
            .map(ProcessDefinitionEntity::getOwnerTeamId)
            .orElse(null);
    if (ownerTeamId == null || !scopeTeamIds.contains(ownerTeamId)) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Access denied");
    }
  }

  // ============================================================
  // PRIVATE — SAFE CROSS-MODULE QUERIES
  // ============================================================

  private String findSourceElementId(
      ProcessInstanceVariableEntity v,
      Long rootScopeKey,
      List<ProcessInstanceElementEntity> elementEntities) {

    Long scope = v.getScopeElementInstanceKey();
    if (scope != null && !scope.equals(rootScopeKey)) {
      return findSourceElementId(scope, elementEntities);
    }
    Instant t = v.getUpdatedAt();
    if (t == null) return null;
    return elementEntities.stream()
        .filter(
            e ->
                e.getActivatedAt() != null
                    && e.getCompletedAt() != null
                    && t.isAfter(e.getActivatedAt())
                    && !t.isAfter(e.getCompletedAt()))
        .map(ProcessInstanceElementEntity::getElementId)
        .findFirst()
        .orElse(null);
  }

  private List<ProcessInstanceJobResponse> safeActiveJobs(UUID instanceId) {
    try {
      return jobs.activeJobs(instanceId);
    } catch (RuntimeException ex) {
      return List.of();
    }
  }

  private List<ProcessInstanceIncidentResponse> safeOpenIncidents(UUID instanceId) {
    try {
      return incidents.openIncidents(instanceId);
    } catch (RuntimeException ex) {
      return List.of();
    }
  }

  // ============================================================
  // PRIVATE — HISTORY HELPERS
  // ============================================================

  private Map<Long, JobProjectionEntity> loadJobsByElementKey(UUID instanceId) {
    return jobs.findByProcessInstanceIdAndStatusIn(instanceId, JOB_HISTORY_STATUSES).stream()
        .filter(j -> j.getElementInstanceKey() != null)
        .collect(Collectors.toMap(JobProjectionEntity::getElementInstanceKey, j -> j, (a, b) -> a));
  }

  private Map<String, Object> collectInputVariables(
      List<ProcessInstanceVariableEntity> rootVariables,
      Map<String, Object> initialVars,
      Instant before) {

    if (before == null) {
      return Map.of();
    }

    Map<String, Object> result = new LinkedHashMap<>();
    if (initialVars != null) {
      initialVars.forEach((k, v) -> result.put(k, unwrapZeebeValue(v)));
    }

    for (ProcessInstanceVariableEntity v : rootVariables) {
      Instant updated = v.getUpdatedAt();
      if (updated == null) continue;
      // Include nếu biến đã tồn tại tại thời điểm element activate
      if (!updated.isAfter(before)) {
        // Projection var override initial var (giá trị mới nhất thắng)
        result.put(v.getVariableName(), unwrapZeebeValue(v.getValue()));
      }
    }
    return result;
  }

  private Map<String, Object> collectOutputVariablesInWindow(
      List<ProcessInstanceVariableEntity> rootVariables, Instant activatedAt, Instant completedAt) {

    if (rootVariables.isEmpty() || activatedAt == null) {
      return Map.of();
    }

    Instant upperBound = completedAt != null ? completedAt : Instant.now();

    Map<String, Object> result = new LinkedHashMap<>();
    for (ProcessInstanceVariableEntity v : rootVariables) {
      Instant updatedAt = v.getUpdatedAt();
      if (updatedAt == null) continue;
      if (!updatedAt.isAfter(activatedAt)) continue;
      if (updatedAt.isAfter(upperBound)) continue;
      result.put(v.getVariableName(), unwrapZeebeValue(v.getValue()));
    }
    return result;
  }

  private Map<Long, List<IncidentEntity>> loadIncidentsByElement(
      UUID instanceId, Set<Long> elementKeys) {

    if (elementKeys.isEmpty()) {
      return Map.of();
    }
    return incidents
        .findByProcessInstanceIdAndElementInstanceKeyIn(instanceId, elementKeys)
        .stream()
        .collect(
            Collectors.groupingBy(
                IncidentEntity::getElementInstanceKey, LinkedHashMap::new, Collectors.toList()));
  }

  private Map<String, Object> collectOutputVariables(List<ProcessInstanceVariableEntity> vars) {
    if (vars.isEmpty()) {
      return Map.of();
    }
    return vars.stream()
        .collect(
            Collectors.toMap(
                ProcessInstanceVariableEntity::getVariableName,
                v -> unwrapZeebeValue(v.getValue()),
                (a, b) -> b,
                LinkedHashMap::new));
  }

  private Long computeDurationMs(ProcessInstanceElementEntity element) {
    if (element.getActivatedAt() == null || element.getCompletedAt() == null) {
      return null;
    }
    return Duration.between(element.getActivatedAt(), element.getCompletedAt()).toMillis();
  }

  private String findSourceElementId(
      Long scopeElementInstanceKey, List<ProcessInstanceElementEntity> elementEntities) {

    if (scopeElementInstanceKey == null) {
      return null;
    }
    return elementEntities.stream()
        .filter(e -> scopeElementInstanceKey.equals(e.getElementInstanceKey()))
        .map(ProcessInstanceElementEntity::getElementId)
        .findFirst()
        .orElse(null);
  }

  // Trả null nếu worker không khai báo version trong metadata.
  private static String extractWorkerVersion(Map<String, Object> metadata) {
    if (metadata == null || metadata.isEmpty()) {
      return null;
    }
    Object version = metadata.get("version");
    if (version == null) {
      return null;
    }
    String normalized = String.valueOf(version).trim();
    return normalized.isEmpty() ? null : normalized;
  }

  /**
   * Zeebe emit variable value dưới dạng wrapper { "value": <actual> }. Bóc lớp vỏ để trả giá trị
   * thực cho client.
   */
  private Object unwrapZeebeValue(Object value) {
    if (value instanceof Map<?, ?> map && map.size() == 1 && map.containsKey("value")) {
      return map.get("value");
    }
    return value;
  }
}

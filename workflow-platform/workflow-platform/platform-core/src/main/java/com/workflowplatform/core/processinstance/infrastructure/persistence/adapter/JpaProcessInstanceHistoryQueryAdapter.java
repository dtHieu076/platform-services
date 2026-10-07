package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.incident.infrastructure.persistence.entity.IncidentJpaEntity;
import com.workflowplatform.core.incident.infrastructure.persistence.repository.IncidentSpringDataRepository;
import com.workflowplatform.core.job.infrastructure.persistence.entity.JobJpaEntity;
import com.workflowplatform.core.job.infrastructure.persistence.repository.JobSpringDataRepository;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessDefinitionJpaEntity;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionSpringDataRepository;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceHistoryQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceHistoryQuery;
import com.workflowplatform.core.processinstance.application.view.*;
import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.*;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.*;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

public final class JpaProcessInstanceHistoryQueryAdapter
    implements ProcessInstanceHistoryQueryPort {

  private static final int ELEMENT_CAP = 1000;
  private static final List<String> JOB_HISTORY_STATUSES =
      List.of("pending", "locked", "completed", "failed", "incident", "cancelled");

  private final ProcessInstanceSpringDataRepository instances;
  private final ProcessInstanceElementSpringDataRepository elements;
  private final ProcessInstanceVariableSpringDataRepository variables;
  private final JobSpringDataRepository jobs;
  private final IncidentSpringDataRepository incidents;
  private final ProcessDefinitionSpringDataRepository processDefinitions;

  public JpaProcessInstanceHistoryQueryAdapter(
      ProcessInstanceSpringDataRepository instances,
      ProcessInstanceElementSpringDataRepository elements,
      ProcessInstanceVariableSpringDataRepository variables,
      JobSpringDataRepository jobs,
      IncidentSpringDataRepository incidents,
      ProcessDefinitionSpringDataRepository processDefinitions) {
    this.instances = instances;
    this.elements = elements;
    this.variables = variables;
    this.jobs = jobs;
    this.incidents = incidents;
    this.processDefinitions = processDefinitions;
  }

  @Override
  public ProcessInstanceHistoryView history(GetProcessInstanceHistoryQuery q) {
    ProcessInstanceJpaEntity instance =
        instances
            .findByIdAndEnvironmentId(q.processInstanceId(), q.environmentId())
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.INSTANCE_NOT_FOUND, "Process instance not found"));

    enforceScope(instance, q.isPlatformAdmin(), q.scopeTeamIds());

    // 1. Elements
    List<ProcessInstanceElementJpaEntity> allElements =
        elements.findByProcessInstanceIdOrderByActivatedAtAsc(instance.getId());

    boolean truncated = allElements.size() > ELEMENT_CAP;
    List<ProcessInstanceElementJpaEntity> elementEntities =
        truncated ? allElements.subList(0, ELEMENT_CAP) : allElements;

    Set<Long> elementKeys =
        elementEntities.stream()
            .map(ProcessInstanceElementJpaEntity::getElementInstanceKey)
            .collect(Collectors.toSet());

    // 2. Jobs (batch)
    Map<Long, JobJpaEntity> jobByElementKey =
        jobs.findByProcessInstanceIdAndStatusIn(instance.getId(), JOB_HISTORY_STATUSES).stream()
            .filter(j -> j.getElementInstanceKey() != null)
            .collect(Collectors.toMap(JobJpaEntity::getElementInstanceKey, j -> j, (a, b) -> a));

    // 3. Variables (batch, scope-filter)
    Map<Long, List<ProcessInstanceVariableJpaEntity>> variablesByScope =
        elementKeys.isEmpty()
            ? Map.of()
            : variables.findByProcessInstanceIdAndScopeIn(instance.getId(), elementKeys).stream()
                .collect(
                    Collectors.groupingBy(
                        ProcessInstanceVariableJpaEntity::getScopeElementInstanceKey,
                        LinkedHashMap::new,
                        Collectors.toList()));

    // 4. Incidents (batch)
    Map<Long, List<IncidentJpaEntity>> incidentsByElement =
        elementKeys.isEmpty()
            ? Map.of()
            : incidents
                .findByProcessInstanceIdAndElementInstanceKeyIn(instance.getId(), elementKeys)
                .stream()
                .collect(
                    Collectors.groupingBy(
                        IncidentJpaEntity::getElementInstanceKey,
                        LinkedHashMap::new,
                        Collectors.toList()));

    // 5. Build element history
    List<ElementHistoryView> elementHistory = new ArrayList<>(elementEntities.size());
    for (ProcessInstanceElementJpaEntity e : elementEntities) {
      Long key = e.getElementInstanceKey();

      JobJpaEntity relatedJob = jobByElementKey.get(key);

      Map<String, Object> outputVars =
          variablesByScope.getOrDefault(key, List.of()).stream()
              .collect(
                  Collectors.toMap(
                      ProcessInstanceVariableJpaEntity::getVariableName,
                      v -> v.getValue() == null ? Map.of() : v.getValue(),
                      (a, b) -> b,
                      LinkedHashMap::new));

      List<IncidentJpaEntity> relatedIncidents = incidentsByElement.getOrDefault(key, List.of());

      List<UUID> relatedIncidentIds =
          relatedIncidents.stream().map(IncidentJpaEntity::getId).toList();

      Long durationMs = null;
      if (e.getActivatedAt() != null && e.getCompletedAt() != null) {
        durationMs = Duration.between(e.getActivatedAt(), e.getCompletedAt()).toMillis();
      }

      elementHistory.add(
          new ElementHistoryView(
              key,
              e.getElementId(),
              e.getElementName(),
              e.getElementType(),
              e.getState(),
              e.getActivatedAt(),
              e.getCompletedAt(),
              relatedJob == null ? null : relatedJob.getLockedByServiceName(),
              relatedJob == null ? null : relatedJob.getWorkerInstanceId(),
              durationMs,
              null,
              outputVars,
              toRelatedJobView(relatedJob),
              relatedIncidentIds));
    }

    // 6. Variable history (gộp tất cả variable có thay đổi — hiện chỉ là snapshot, MVP chưa có
    // history bảng)
    List<VariableHistoryView> variableHistory =
        elementKeys.isEmpty()
            ? List.of()
            : variables.findByProcessInstanceIdAndScopeIn(instance.getId(), elementKeys).stream()
                .map(
                    v ->
                        new VariableHistoryView(
                            v.getVariableName(),
                            null,
                            v.getValue() == null ? Map.of() : v.getValue(),
                            null,
                            null,
                            v.getUpdatedAt(),
                            v.getScopeElementInstanceKey(),
                            findSourceElementId(v.getScopeElementInstanceKey(), elementEntities)))
                .toList();

    // 7. Incident history
    List<IncidentHistoryView> incidentHistory =
        elementKeys.isEmpty()
            ? List.of()
            : incidents
                .findByProcessInstanceIdAndElementInstanceKeyIn(instance.getId(), elementKeys)
                .stream()
                .map(
                    i ->
                        new IncidentHistoryView(
                            i.getId(),
                            i.getIncidentType(),
                            i.getIncidentMessage(),
                            i.getStatus(),
                            i.getRetryAttempts(),
                            i.getResolvedAt(),
                            i.getResolutionNote(),
                            i.getElementInstanceKey(),
                            i.getElementId(),
                            null))
                .toList();

    // 8. Admin actions — MVP chưa query audit_logs từ đây
    List<AdminActionItemView> adminActions = List.of();

    // 9. Instance metadata
    String processKey = instance.getProcessKey();
    String businessKey = instance.getBusinessKey();

    return new ProcessInstanceHistoryView(
        instance.getId(),
        processKey,
        businessKey,
        instance.getStartTime(),
        instance.getEndTime(),
        instance.getStatus(),
        elementHistory,
        variableHistory,
        incidentHistory,
        adminActions,
        truncated);
  }

  private String findSourceElementId(
      Long scopeElementInstanceKey, List<ProcessInstanceElementJpaEntity> elements) {
    if (scopeElementInstanceKey == null) return null;
    return elements.stream()
        .filter(e -> scopeElementInstanceKey.equals(e.getElementInstanceKey()))
        .map(ProcessInstanceElementJpaEntity::getElementId)
        .findFirst()
        .orElse(null);
  }

  private RelatedJobView toRelatedJobView(JobJpaEntity j) {
    if (j == null) return null;
    return new RelatedJobView(
        j.getId(),
        j.getZeebeJobKey(),
        j.getStatus(),
        j.getWorkerInstanceId(),
        j.getRetryCount(),
        j.getProcessingDurationMs(),
        j.getErrorMessage());
  }

  private void enforceScope(
      ProcessInstanceJpaEntity instance, boolean isPlatformAdmin, Set<UUID> scopeTeamIds) {
    if (isPlatformAdmin) return;
    if (scopeTeamIds == null
        || scopeTeamIds.isEmpty()
        || instance.getProcessDefinitionId() == null) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Access denied");
    }
    UUID ownerTeamId =
        processDefinitions
            .findById(instance.getProcessDefinitionId())
            .map(ProcessDefinitionJpaEntity::getOwnerTeamId)
            .orElse(null);
    if (ownerTeamId == null || !scopeTeamIds.contains(ownerTeamId)) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Access denied");
    }
  }
}

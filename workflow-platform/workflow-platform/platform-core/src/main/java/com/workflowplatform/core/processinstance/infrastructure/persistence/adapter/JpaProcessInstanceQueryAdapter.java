package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity.UserJpaEntity;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.UserSpringDataRepository;
import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceJpaEntity;
import com.workflowplatform.core.integration.infrastructure.persistence.repository.ServiceSpringDataRepository;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessDefinitionJpaEntity;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.repository.ProcessDefinitionSpringDataRepository;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceElementRepositoryPort;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceVariableRepositoryPort;
import com.workflowplatform.core.processinstance.application.query.*;
import com.workflowplatform.core.processinstance.application.view.*;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceElement;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstanceVariable;
import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceJpaEntity;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceSpringDataRepository;
import com.workflowplatform.core.processinstance.infrastructure.persistence.specification.ProcessInstanceJpaSpecification;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

public final class JpaProcessInstanceQueryAdapter implements ProcessInstanceQueryPort {
  private final ProcessInstanceSpringDataRepository repo;
  private final IncidentQueryPort incidents;
  private final JobQueryPort jobs;
  private final ProcessDefinitionSpringDataRepository processDefinitions;
  private final UserSpringDataRepository users;
  private final ServiceSpringDataRepository services;
  private final ProcessInstanceElementRepositoryPort elements;
  private final ProcessInstanceVariableRepositoryPort variables;

  public JpaProcessInstanceQueryAdapter(
      ProcessInstanceSpringDataRepository repo,
      IncidentQueryPort incidents,
      JobQueryPort jobs,
      ProcessDefinitionSpringDataRepository processDefinitions,
      UserSpringDataRepository users,
      ServiceSpringDataRepository services,
      ProcessInstanceElementRepositoryPort elements,
      ProcessInstanceVariableRepositoryPort variables) {
    this.repo = Objects.requireNonNull(repo, "repo");
    this.incidents = Objects.requireNonNull(incidents, "incidents");
    this.jobs = Objects.requireNonNull(jobs, "jobs");
    this.processDefinitions = Objects.requireNonNull(processDefinitions, "processDefinitions");
    this.users = Objects.requireNonNull(users, "users");
    this.services = Objects.requireNonNull(services, "services");
    this.elements = Objects.requireNonNull(elements, "elements");
    this.variables = Objects.requireNonNull(variables, "variables");
  }

  @Override
  public ProcessInstancePageView list(ListProcessInstancesQuery q) {
    Objects.requireNonNull(q, "query is required");

    PageRequest pageRequest =
        PageRequest.of(q.page() - 1, q.pageSize(), buildSort(q.sortBy(), q.sortDir()));
    Specification<ProcessInstanceJpaEntity> spec = ProcessInstanceJpaSpecification.list(q);
    Page<ProcessInstanceJpaEntity> page = repo.findAll(spec, pageRequest);

    var entities = page.getContent();

    Map<UUID, String> processNameById = batchProcessNames(entities);
    Map<UUID, String> userNameById = batchUserNames(entities);
    Map<UUID, String> serviceNameById = batchServiceNames(entities);

    List<ProcessInstanceListItemView> items =
        entities.stream()
            .map(e -> toListItem(e, processNameById, userNameById, serviceNameById))
            .toList();

    return new ProcessInstancePageView(items, page.getTotalElements(), q.page(), q.pageSize());
  }

  public ProcessInstanceView get(GetProcessInstanceByIdQuery q) {
    var e = repo.findByIdAndEnvironmentId(q.processInstanceId(), q.environmentId()).orElseThrow();
    return new ProcessInstanceView(
        e.getId(),
        e.getZeebeProcessInstanceKey(),
        e.getProcessDefinitionId(),
        e.getProcessKey(),
        e.getProcessVersion(),
        e.getBusinessKey(),
        e.getStatus(),
        e.getStartedByType(),
        e.getStartTime(),
        e.getEndTime());
  }

  @Override
  public ProcessInstanceDetailView detail(GetProcessInstanceDetailQuery q) {
    Objects.requireNonNull(q, "query is required");

    ProcessInstanceJpaEntity e =
        repo.findByIdAndEnvironmentId(q.processInstanceId(), q.environmentId())
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.INSTANCE_NOT_FOUND, "Process instance not found"));

    enforceScope(e, q.isPlatformAdmin(), q.scopeTeamIds());

    String processName = resolveProcessName(e.getProcessDefinitionId());
    String startedByName = resolveStartedByName(e);

    List<ProcessInstanceElementView> activeElements =
        q.includeActiveElements()
            ? elements.findActiveByProcessInstanceId(e.getId()).stream()
                .map(this::toElementView)
                .toList()
            : List.of();

    List<ProcessInstanceVariableView> variableViews =
        q.includeVariables()
            ? variables.findByProcessInstanceId(e.getId()).stream()
                .map(this::toVariableView)
                .toList()
            : List.of();

    List<ProcessInstanceJobView> jobViews;
    try {
      jobViews = jobs.activeJobs(e.getId());
    } catch (RuntimeException ex) {
      jobViews = List.of();
    }

    List<ProcessInstanceIncidentView> incidentViews;
    try {
      incidentViews = incidents.openIncidents(e.getId());
    } catch (RuntimeException ex) {
      incidentViews = List.of();
    }

    return new ProcessInstanceDetailView(
        e.getId(),
        e.getZeebeProcessInstanceKey(),
        e.getProcessDefinitionId(),
        e.getProcessKey(),
        processName,
        e.getProcessVersion(),
        e.getBusinessKey(),
        e.getStatus(),
        e.getStartedByType(),
        startedByName,
        e.getStartTime(),
        e.getEndTime(),
        e.getTerminateReason(),
        activeElements,
        variableViews,
        jobViews,
        incidentViews);
  }

  @Override
  public ProcessInstanceSummaryView summary(GetProcessInstanceSummaryQuery q) {
    Objects.requireNonNull(q, "query is required");

    ProcessInstanceJpaEntity e =
        repo.findByIdAndEnvironmentId(q.processInstanceId(), q.environmentId())
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.INSTANCE_NOT_FOUND, "Process instance not found"));

    enforceScope(e, q.isPlatformAdmin(), q.scopeTeamIds());

    int activeCount = elements.findActiveByProcessInstanceId(e.getId()).size();
    int incidentCount = (int) incidents.countOpenIncidents(e.getId());

    return new ProcessInstanceSummaryView(
        e.getId(), e.getStatus(), activeCount, incidentCount, e.getEndTime());
  }

  public List<ProcessInstanceView> lookup(LookupProcessInstancesQuery q) {
    return repo.findAll(PageRequest.of(0, Math.max(1, Math.min(q.limit(), 50)))).stream()
        .map(
            e ->
                new ProcessInstanceView(
                    e.getId(),
                    e.getZeebeProcessInstanceKey(),
                    e.getProcessDefinitionId(),
                    e.getProcessKey(),
                    e.getProcessVersion(),
                    e.getBusinessKey(),
                    e.getStatus(),
                    e.getStartedByType(),
                    e.getStartTime(),
                    e.getEndTime()))
        .toList();
  }

  private Sort buildSort(String sortBy, String sortDir) {
    String property =
        switch (sortBy == null ? "" : sortBy) {
          case "endTime", "status", "processKey", "businessKey" -> sortBy;
          default -> "startTime";
        };
    Sort.Direction direction =
        "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    // Tie-breaker: id ASC để page ổn định khi nhiều row cùng giá trị sort
    return Sort.by(direction, property).and(Sort.by(Sort.Direction.ASC, "id"));
  }

  private Map<UUID, String> batchProcessNames(List<ProcessInstanceJpaEntity> entities) {
    Set<UUID> ids =
        entities.stream()
            .map(ProcessInstanceJpaEntity::getProcessDefinitionId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    if (ids.isEmpty()) {
      return Map.of();
    }
    return processDefinitions.findAllById(ids).stream()
        .collect(
            Collectors.toMap(
                ProcessDefinitionJpaEntity::getId,
                ProcessDefinitionJpaEntity::getName,
                (a, b) -> a));
  }

  private Map<UUID, String> batchUserNames(List<ProcessInstanceJpaEntity> entities) {
    Set<UUID> ids =
        entities.stream()
            .filter(e -> "user".equalsIgnoreCase(e.getStartedByType()))
            .map(ProcessInstanceJpaEntity::getStartedByUserId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    if (ids.isEmpty()) {
      return Map.of();
    }
    return users.findAllById(ids).stream()
        .collect(
            Collectors.toMap(UserJpaEntity::getId, UserJpaEntity::getDisplayName, (a, b) -> a));
  }

  private Map<UUID, String> batchServiceNames(List<ProcessInstanceJpaEntity> entities) {
    Set<UUID> ids =
        entities.stream()
            .filter(e -> "service".equalsIgnoreCase(e.getStartedByType()))
            .map(ProcessInstanceJpaEntity::getStartedByServiceId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    if (ids.isEmpty()) {
      return Map.of();
    }
    return services.findAllById(ids).stream()
        .collect(Collectors.toMap(ServiceJpaEntity::getId, ServiceJpaEntity::getName, (a, b) -> a));
  }

  private ProcessInstanceListItemView toListItem(
      ProcessInstanceJpaEntity e,
      Map<UUID, String> processNameById,
      Map<UUID, String> userNameById,
      Map<UUID, String> serviceNameById) {
    return new ProcessInstanceListItemView(
        e.getId(),
        e.getZeebeProcessInstanceKey(),
        e.getProcessDefinitionId(),
        e.getProcessKey(),
        processNameById.get(e.getProcessDefinitionId()),
        e.getProcessVersion(),
        e.getBusinessKey(),
        e.getStatus(),
        e.getStartedByType(),
        resolveStartedByName(e, userNameById, serviceNameById),
        (int) incidents.countOpenIncidents(e.getId()),
        e.getStartTime(),
        e.getEndTime());
  }

  private String resolveStartedByName(
      ProcessInstanceJpaEntity e,
      Map<UUID, String> userNameById,
      Map<UUID, String> serviceNameById) {
    String type = e.getStartedByType();
    if ("user".equalsIgnoreCase(type)) {
      return userNameById.get(e.getStartedByUserId());
    }
    if ("service".equalsIgnoreCase(type)) {
      return serviceNameById.get(e.getStartedByServiceId());
    }
    return null;
  }

  private void enforceScope(
      ProcessInstanceJpaEntity e, boolean isPlatformAdmin, Set<UUID> scopeTeamIds) {
    if (isPlatformAdmin) {
      return;
    }
    if (scopeTeamIds == null || scopeTeamIds.isEmpty() || e.getProcessDefinitionId() == null) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Access denied");
    }
    UUID ownerTeamId =
        processDefinitions
            .findById(e.getProcessDefinitionId())
            .map(ProcessDefinitionJpaEntity::getOwnerTeamId)
            .orElse(null);

    if (ownerTeamId == null || !scopeTeamIds.contains(ownerTeamId)) {
      throw BusinessException.of(ErrorCode.ACCESS_DENIED, "Access denied");
    }
  }

  private String resolveProcessName(UUID processDefinitionId) {
    if (processDefinitionId == null) return null;
    return processDefinitions
        .findById(processDefinitionId)
        .map(ProcessDefinitionJpaEntity::getName)
        .orElse(null);
  }

  private String resolveStartedByName(ProcessInstanceJpaEntity e) {
    String type = e.getStartedByType();
    if ("user".equalsIgnoreCase(type) && e.getStartedByUserId() != null) {
      return users.findById(e.getStartedByUserId()).map(UserJpaEntity::getDisplayName).orElse(null);
    }
    if ("service".equalsIgnoreCase(type) && e.getStartedByServiceId() != null) {
      return services
          .findById(e.getStartedByServiceId())
          .map(ServiceJpaEntity::getName)
          .orElse(null);
    }
    return null;
  }

  private ProcessInstanceElementView toElementView(ProcessInstanceElement element) {
    return new ProcessInstanceElementView(
        element.elementInstanceKey() == null ? null : element.elementInstanceKey().value(),
        element.elementId() == null ? null : element.elementId().value(),
        element.elementName() == null ? null : element.elementName().value(),
        element.elementType() == null ? null : element.elementType().value(),
        element.state(),
        element.activatedAt(),
        element.completedAt());
  }

  private ProcessInstanceVariableView toVariableView(ProcessInstanceVariable v) {
    return new ProcessInstanceVariableView(
        v.name() == null ? null : v.name().value(),
        v.value(),
        v.scopeElementInstanceKey() == null ? null : v.scopeElementInstanceKey().value(),
        v.updatedAt());
  }
}

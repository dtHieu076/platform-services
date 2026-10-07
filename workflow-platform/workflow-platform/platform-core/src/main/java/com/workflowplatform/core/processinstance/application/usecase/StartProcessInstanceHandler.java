package com.workflowplatform.core.processinstance.application.usecase;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import com.workflowplatform.core.processinstance.application.command.StartProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.mapper.ProcessInstanceViewMapper;
import com.workflowplatform.core.processinstance.application.port.in.StartProcessInstanceUseCase;
import com.workflowplatform.core.processinstance.application.port.out.AuditLogPort;
import com.workflowplatform.core.processinstance.application.port.out.CurrentActorPort;
import com.workflowplatform.core.processinstance.application.port.out.ProcessDefinitionLookupPort;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceRepositoryPort;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineAppendPort;
import com.workflowplatform.core.processinstance.application.port.out.ServiceProcessPermissionPort;
import com.workflowplatform.core.processinstance.application.port.out.ZeebeProcessInstanceCommandPort;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstance;
import com.workflowplatform.core.processinstance.domain.policy.StartProcessInstancePolicy;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventSource;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventType;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class StartProcessInstanceHandler implements StartProcessInstanceUseCase {

  private static final long MAX_VARIABLES_SIZE_BYTES = 1024L * 1024L;
  private static final String BUSINESS_KEY_VARIABLE = "businessKey";

  private final ProcessDefinitionLookupPort definitions;
  private final ZeebeProcessInstanceCommandPort zeebe;
  private final ProcessInstanceRepositoryPort instances;
  private final AuditLogPort audit;
  private final CurrentActorPort currentActor;
  private final StartProcessInstancePolicy policy;
  private final ProcessInstanceViewMapper mapper;
  private final Clock clock;
  private final ObjectMapper objectMapper;
  private final ServiceProcessPermissionPort serviceProcessPermissions;
  private final ProcessInstanceTimelineAppendPort timeline;

  public StartProcessInstanceHandler(
      ProcessDefinitionLookupPort definitions,
      ZeebeProcessInstanceCommandPort zeebe,
      ProcessInstanceRepositoryPort instances,
      AuditLogPort audit,
      CurrentActorPort currentActor,
      StartProcessInstancePolicy policy,
      ProcessInstanceViewMapper mapper,
      Clock clock,
      ObjectMapper objectMapper,
      ServiceProcessPermissionPort serviceProcessPermissions,
      ProcessInstanceTimelineAppendPort timeline) {
    this.definitions = Objects.requireNonNull(definitions, "definitions");
    this.zeebe = Objects.requireNonNull(zeebe, "zeebe");
    this.instances = Objects.requireNonNull(instances, "instances");
    this.audit = Objects.requireNonNull(audit, "audit");
    this.currentActor = Objects.requireNonNull(currentActor, "currentActor");
    this.policy = Objects.requireNonNull(policy, "policy");
    this.mapper = Objects.requireNonNull(mapper, "mapper");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    this.serviceProcessPermissions =
        Objects.requireNonNull(serviceProcessPermissions, "serviceProcessPermissions");
    this.timeline = Objects.requireNonNull(timeline, "timeline");
  }

  @Override
  public ProcessInstanceView execute(StartProcessInstanceCommand input) {
    Objects.requireNonNull(input, "input");

    ActorPrincipal actor = currentActor.requireCurrentActor();
    if (actor.isSystem()) {
      throw BusinessException.of(
          ErrorCode.UNAUTHENTICATED, "Authenticated actor is required to start a process instance");
    }

    var definition =
        definitions.requireActiveByProcessKey(input.environmentId(), input.processKey());
    policy.validate(definition.active(), true);

    enforceStartPermission(actor, definition);

    Map<String, Object> effectiveVariables =
        mergeBusinessKey(input.variables(), input.businessKey());
    validateVariablesSize(effectiveVariables);

    var started = zeebe.start(input.processKey(), effectiveVariables, input.businessKey());

    UUID startedByUserId = null;
    UUID startedByServiceId = null;
    String startedByType;
    if (actor.isUser()) {
      startedByType = "user";
      startedByUserId = actor.id();
    } else if (actor.isService()) {
      startedByType = "service";
      startedByServiceId = actor.id();
    } else {
      startedByType = "system";
    }

    var saved =
        instances.save(
            ProcessInstance.create(
                input.environmentId(),
                definition.processDefinitionId(),
                definition.latestVersion(),
                definition.processKey(),
                input.businessKey(),
                started.zeebeProcessInstanceKey(),
                startedByType,
                startedByUserId,
                startedByServiceId,
                effectiveVariables,
                clock.instant()));

    Map<String, Object> auditDetails = new HashMap<>();
    if (input.callerReference() != null && !input.callerReference().isBlank()) {
      auditDetails.put("callerReference", input.callerReference());
    }

    audit.record(
        input.environmentId(),
        "instance.start",
        saved.id().value(),
        null,
        actor.id(),
        auditDetails);

    timeline.append(
        AppendTimelineEventCommand.builder()
            .processInstanceId(saved.id().value())
            .environmentId(input.environmentId())
            .occurredAt(clock.instant())
            .eventType(TimelineEventType.INSTANCE_STARTED)
            .source(TimelineEventSource.CORE)
            .actorType(actor.actorType().name())
            .actorId(actor.id())
            .variablesReceived(effectiveVariables)
            // .correlationId(CorrelationContext.current()) // nếu có context
            .metadata(
                Map.of(
                    "processKey",
                    input.processKey(),
                    "businessKey",
                    input.businessKey() == null ? "" : input.businessKey()))
            .build());

    return mapper.toView(saved);
  }

  private void enforceStartPermission(
      ActorPrincipal actor, ProcessDefinitionLookupPort.DefinitionInfo definition) {

    if (actor.isPlatformAdmin()) {
      return;
    }

    if (actor.isUser()) {
      UUID ownerTeamId = definition.ownerTeamId();
      if (ownerTeamId == null || !actor.teamScopeIds().contains(ownerTeamId)) {
        throw BusinessException.of(
            ErrorCode.ACCESS_DENIED, "Process definition is outside the actor team scope");
      }
      return;
    }

    if (actor.isService()) {
      if (!serviceProcessPermissions.isGranted(actor.id(), definition.processDefinitionId())) {
        throw BusinessException.of(
            ErrorCode.SERVICE_NOT_AUTHORIZED,
            "Service is not authorized to start process '"
                + definition.processKey()
                + "'. Contact process owner to grant "
                + "service_process_permission for this service.");
      }
      return;
    }

    // Defensive: nếu có actor type mới trong tương lai, deny mặc định.
    throw BusinessException.of(
        ErrorCode.ACCESS_DENIED,
        "Unsupported actor type for starting process instance: " + actor.actorType());
  }

  private Map<String, Object> mergeBusinessKey(Map<String, Object> variables, String businessKey) {
    Map<String, Object> base = variables == null ? Map.of() : variables;
    if (businessKey == null || businessKey.isBlank()) {
      return base;
    }
    Map<String, Object> merged = new HashMap<>(base);
    merged.put(BUSINESS_KEY_VARIABLE, businessKey);
    return merged;
  }

  private void validateVariablesSize(Map<String, Object> variables) {
    if (variables == null || variables.isEmpty()) {
      return;
    }
    try {
      byte[] serialized = objectMapper.writeValueAsBytes(variables);
      if (serialized.length > MAX_VARIABLES_SIZE_BYTES) {
        throw BusinessException.of(ErrorCode.VARIABLE_SIZE_EXCEEDED, "Variables exceed 1 MB limit");
      }
    } catch (JsonProcessingException exception) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Variables must be JSON-serializable");
    }
  }
}

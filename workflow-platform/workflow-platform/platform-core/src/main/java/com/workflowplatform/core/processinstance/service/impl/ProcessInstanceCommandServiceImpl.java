package com.workflowplatform.core.processinstance.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher.OutboundWebhookMessage;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime.WsCoalescingQueue;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime.WsUpdate;
import com.workflowplatform.core.processdefinition.service.ProcessDefinitionRecoveryService;
import com.workflowplatform.core.processinstance.dto.request.AppendTimelineEventRequest;
import com.workflowplatform.core.processinstance.dto.request.BulkTerminatePreviewRequest;
import com.workflowplatform.core.processinstance.dto.request.BulkTerminateRequest;
import com.workflowplatform.core.processinstance.dto.request.MoveTokenRequest;
import com.workflowplatform.core.processinstance.dto.request.StartProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.request.TerminateProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.request.UpdateVariableRequest;
import com.workflowplatform.core.processinstance.dto.response.BulkTerminatePreviewResponse;
import com.workflowplatform.core.processinstance.dto.response.BulkTerminateResultResponse;
import com.workflowplatform.core.processinstance.dto.response.MoveTokenResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceResponse;
import com.workflowplatform.core.processinstance.dto.response.VariableOverrideResponse;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.entity.enums.StartedByType;
import com.workflowplatform.core.processinstance.entity.enums.TimelineEventSource;
import com.workflowplatform.core.processinstance.entity.enums.TimelineEventType;
import com.workflowplatform.core.processinstance.integration.adapter.BpmnElementNameResolver;
import com.workflowplatform.core.processinstance.integration.port.BackgroundJobPort;
import com.workflowplatform.core.processinstance.integration.port.ProcessDefinitionLookupPort;
import com.workflowplatform.core.processinstance.integration.port.ServiceProcessPermissionPort;
import com.workflowplatform.core.processinstance.integration.port.ZeebeProcessInstanceCommandPort;
import com.workflowplatform.core.processinstance.integration.port.ZeebeProcessInstanceModificationPort;
import com.workflowplatform.core.processinstance.mapper.ProcessInstanceMapper;
import com.workflowplatform.core.processinstance.pipeline.InstanceStateCommandWriter;
import com.workflowplatform.core.processinstance.policy.BulkTerminateProcessInstancePolicy;
import com.workflowplatform.core.processinstance.policy.HighRiskOperationPolicy;
import com.workflowplatform.core.processinstance.policy.StartProcessInstancePolicy;
import com.workflowplatform.core.processinstance.repository.ProcessInstanceRepository;
import com.workflowplatform.core.processinstance.service.ProcessInstanceCommandService;
import com.workflowplatform.core.processinstance.service.ProcessInstanceTimelineService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.CachePort;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.workflowengine.exception.WorkflowResourceNotFoundException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ProcessInstanceCommandServiceImpl implements ProcessInstanceCommandService {
  private static final long MAX_VARIABLES_SIZE_BYTES = 1024L * 1024L;
  private static final String BUSINESS_KEY_VARIABLE = "businessKey";
  private static final String RESOURCE_TYPE = "process_instance";
  private static final String ENV_CACHE_PREFIX = "zeebe:env:";
  private static final java.time.Duration ENV_CACHE_TTL = java.time.Duration.ofMinutes(10);
  private final ProcessInstanceRepository repo;
  // Integration ports
  private final ProcessDefinitionLookupPort definitions;
  private final ZeebeProcessInstanceCommandPort zeebe;
  private final ProcessDefinitionRecoveryService recoveryService;
  private final ZeebeProcessInstanceModificationPort zeebeModification;
  private final ServiceProcessPermissionPort servicePermissions;
  private final BackgroundJobPort backgroundJobs;
  // Cross-module + shared
  private final ProcessInstanceTimelineService timeline;
  private final AuditLogWriter auditLog;
  private final WsCoalescingQueue wsQueue;
  private final ActorContextPort actorContext;
  private final ClockPort clock;
  private final ObjectMapper objectMapper;
  private final CachePort cache;
  private final InstanceStateCommandWriter stateWriter;
  private final OutboundWebhookPublisher outboundWebhookPublisher;
  // Policies
  private final StartProcessInstancePolicy startPolicy;
  private final HighRiskOperationPolicy highRiskPolicy;
  private final BulkTerminateProcessInstancePolicy bulkPolicy;

  private final BpmnElementNameResolver elementNameResolver;

  // ============================================================
  // 1. START
  // ============================================================
  @Override
  public ProcessInstanceResponse start(UUID environmentId, StartProcessInstanceRequest request) {
    Objects.requireNonNull(request, "request");
    ActorPrincipal actor = actorContext.requireCurrentActor();
    if (actor.isSystem()) {
      throw BusinessException.of(
          ErrorCode.UNAUTHENTICATED, "Authenticated actor is required to start a process instance");
    }
    var definition = definitions.requireActiveByProcessKey(environmentId, request.processKey());
    // Chuẩn bị BPMN element metadata khi PostgreSQL còn hoạt động.
    elementNameResolver.warmup(definition.processDefinitionId(), definition.latestVersion());
    startPolicy.requireProcessActive(definition.active());
    enforceStartPermission(actor, definition);
    Map<String, Object> effectiveVariables =
        mergeBusinessKey(request.variables(), request.businessKey());
    validateVariablesSize(effectiveVariables);
    // lazy recovery khi Zeebe mất process definition
    ZeebeProcessInstanceCommandPort.StartResult started;
    try {
      started = zeebe.start(request.processKey(), effectiveVariables, request.businessKey());
    } catch (WorkflowResourceNotFoundException notFound) {
      log.warn(
          "process_instance_start_recovery_triggered processKey={} environmentId={}"
              + " processDefinitionId={} latestVersion={}",
          request.processKey(),
          environmentId,
          definition.processDefinitionId(),
          definition.latestVersion());
      boolean recovered =
          recoveryService.redeployLatest(
              definition.processDefinitionId(), definition.latestVersion());
      if (!recovered) {
        throw notFound;
      }
      started = zeebe.start(request.processKey(), effectiveVariables, request.businessKey());
    }
    Long zeebeKey = started.zeebeProcessInstanceKey();

    Instant startedAt = clock.now();

    // Giữ cache Environment hiện tại để tương thích các luồng cũ.
    cache.put(ENV_CACHE_PREFIX + zeebeKey, environmentId.toString(), ENV_CACHE_TTL);

    // Seed Process Instance State vào RocksDB.
    // Không chờ Zeebe Export phải truy vấn PostgreSQL để tạo state ban đầu.
    stateWriter.ensureInitialState(
        zeebeKey,
        environmentId,
        definition.processDefinitionId(),
        definition.latestVersion(),
        definition.processKey(),
        request.businessKey(),
        startedAt);

    final StartedByType startedByType;
    final UUID startedByUserId;
    final UUID startedByServiceId;
    if (actor.isUser()) {
      startedByType = StartedByType.USER;
      startedByUserId = actor.id();
      startedByServiceId = null;
    } else if (actor.isService()) {
      startedByType = StartedByType.SERVICE;
      startedByUserId = null;
      startedByServiceId = actor.id();
    } else {
      startedByType = StartedByType.SYSTEM;
      startedByUserId = null;
      startedByServiceId = null;
    }
    ProcessInstanceEntity saved =
        repo.findByZeebeProcessInstanceKey(zeebeKey)
            .map(existing -> {
              if (existing.isPlaceholder()) {
                // Export đã đến trước → enrich placeholder
                existing.enrichFromStart(
                    environmentId,
                    definition.processDefinitionId(),
                    definition.latestVersion(),
                    definition.processKey(),
                    request.businessKey(),
                    startedByType,
                    startedByUserId,
                    startedByServiceId,
                    effectiveVariables);
                return repo.save(existing);
              }
              // Đã có instance thật → đây là bất thường (double start)
              log.warn(
                  "process_instance_start_duplicate zeebeKey={} existingStatus={}",
                  zeebeKey,
                  existing.getStatus());
              return existing;
            })
            .orElseGet(() ->
                repo.save(
                    ProcessInstanceEntity.create(
                        environmentId,
                        definition.processDefinitionId(),
                        definition.latestVersion(),
                        definition.processKey(),
                        request.businessKey(),
                        zeebeKey,
                        startedByType,
                        startedByUserId,
                        startedByServiceId,
                        effectiveVariables,
                        startedAt)));
    afterCommit(() ->
        wsQueue.offer(
            new WsUpdate(
                environmentId,
                saved.getId(),
                WsUpdate.WsEventType.INSTANCE_STATUS,
                Map.of(
                    "status",
                    saved.getStatus(),
                    "activeElements",
                    0,
                    "endTime",
                    saved.getEndTime() == null ? "" : saved.getEndTime().toString()),
                clock.now())));
    Map<String, Object> auditDetails = new HashMap<>();
    if (request.callerReference() != null && !request.callerReference().isBlank()) {
      auditDetails.put("callerReference", request.callerReference());
    }
    auditLog.write(
        AppendAuditLogRequest.forCurrentActorAction(
            environmentId,
            "instance.start",
            RESOURCE_TYPE,
            saved.getId().toString(),
            null,
            null,
            auditDetails,
            null));
    timeline.append(
        AppendTimelineEventRequest.builder()
            .processInstanceId(saved.getId())
            .environmentId(environmentId)
            .occurredAt(clock.now())
            .eventType(TimelineEventType.INSTANCE_STARTED)
            .source(TimelineEventSource.CORE)
            .actorType(actor.actorType().name())
            .actorId(actor.id())
            .variablesReceived(effectiveVariables)
            .metadata(
                Map.of(
                    "processKey",
                    request.processKey(),
                    "businessKey",
                    request.businessKey() == null ? "" : request.businessKey()))
            .build());
    UUID teamId = definition.ownerTeamId();
    afterCommit(() ->
        publishInstanceStartedEvent(
            environmentId,
            saved,
            definition.processDefinitionId(),
            definition.processKey(),
            teamId,
            request.businessKey(),
            actor.id()));
    return ProcessInstanceMapper.toResponse(saved);
  }

  // ============================================================
  // 2. SUSPEND
  // ============================================================
  @Override
  public ProcessInstanceResponse suspend(UUID environmentId, UUID instanceId, UUID actorId) {
    ProcessInstanceEntity entity = loadOrThrow(environmentId, instanceId);
    entity.suspend();
    // Command path ghi thẳng vào RocksDB — Zeebe không emit event riêng cho suspend.
    stateWriter.updateStatus(entity.getZeebeProcessInstanceKey(), entity.getStatus());
    afterCommit(() ->
        wsQueue.offer(
            new WsUpdate(
                environmentId,
                entity.getId(),
                WsUpdate.WsEventType.INSTANCE_STATUS,
                Map.of(
                    "status",
                    entity.getStatus(),
                    "endTime",
                    entity.getEndTime() == null ? "" : entity.getEndTime().toString()),
                clock.now())));
    auditLog.write(
        AppendAuditLogRequest.forCurrentActorAction(
            environmentId,
            "instance.suspend",
            RESOURCE_TYPE,
            entity.getId().toString(),
            null,
            null,
            null,
            null));
    timeline.append(
        AppendTimelineEventRequest.builder()
            .processInstanceId(entity.getId())
            .environmentId(environmentId)
            .occurredAt(clock.now())
            .eventType(TimelineEventType.INSTANCE_SUSPENDED)
            .source(TimelineEventSource.CORE)
            .actorId(actorId)
            .metadata(Map.of())
            .build());
    afterCommit(() -> publishInstanceEvent(environmentId, "instance.suspended", entity, actorId));
    return ProcessInstanceMapper.toResponse(entity);
  }

  // ============================================================
  // 3. RESUME
  // ============================================================
  @Override
  public ProcessInstanceResponse resume(UUID environmentId, UUID instanceId, UUID actorId) {
    ProcessInstanceEntity entity = loadOrThrow(environmentId, instanceId);
    entity.resume();
    stateWriter.updateStatus(entity.getZeebeProcessInstanceKey(), entity.getStatus());
    afterCommit(() ->
        wsQueue.offer(
            new WsUpdate(
                environmentId,
                entity.getId(),
                WsUpdate.WsEventType.INSTANCE_STATUS,
                Map.of(
                    "status",
                    entity.getStatus(),
                    "endTime",
                    entity.getEndTime() == null ? "" : entity.getEndTime().toString()),
                clock.now())));
    auditLog.write(
        AppendAuditLogRequest.forCurrentActorAction(
            environmentId,
            "instance.resume",
            RESOURCE_TYPE,
            entity.getId().toString(),
            null,
            null,
            null,
            null));
    timeline.append(
        AppendTimelineEventRequest.builder()
            .processInstanceId(entity.getId())
            .environmentId(environmentId)
            .occurredAt(clock.now())
            .eventType(TimelineEventType.INSTANCE_RESUMED)
            .source(TimelineEventSource.CORE)
            .actorId(actorId)
            .build());
    afterCommit(() -> publishInstanceEvent(environmentId, "instance.resumed", entity, actorId));
    return ProcessInstanceMapper.toResponse(entity);
  }

  // ============================================================
  // 4. TERMINATE
  // ============================================================
  @Override
  public ProcessInstanceResponse terminate(
      UUID environmentId, UUID instanceId, TerminateProcessInstanceRequest request, UUID actorId) {
    ProcessInstanceEntity current = loadOrThrow(environmentId, instanceId);
    // HTTP concern: xác nhận thao tác nguy hiểm
    highRiskPolicy.requireConfirmed(request.confirm());
    // Cancel trên Zeebe TRƯỚC khi đổi state (giống code cũ)
    zeebe.cancel(current.getZeebeProcessInstanceKey());
    // Entity tự validate state + reason
    current.terminate(request.reason(), clock.now());
    stateWriter.updateStatus(current.getZeebeProcessInstanceKey(), current.getStatus());
    ProcessInstanceEntity saved = repo.save(current);
    afterCommit(() ->
        wsQueue.offer(
            new WsUpdate(
                environmentId,
                saved.getId(),
                WsUpdate.WsEventType.INSTANCE_STATUS,
                Map.of(
                    "status",
                    saved.getStatus(),
                    "endTime",
                    saved.getEndTime() == null ? "" : saved.getEndTime().toString()),
                clock.now())));
    auditLog.write(
        AppendAuditLogRequest.forCurrentActorAction(
            environmentId,
            "instance.terminate",
            RESOURCE_TYPE,
            saved.getId().toString(),
            null,
            null,
            null,
            request.reason()));
    timeline.append(
        AppendTimelineEventRequest.builder()
            .processInstanceId(saved.getId())
            .environmentId(environmentId)
            .occurredAt(clock.now())
            .eventType(TimelineEventType.INSTANCE_TERMINATED)
            .source(TimelineEventSource.CORE)
            .actorId(actorId)
            .metadata(Map.of("reason", request.reason() == null ? "" : request.reason()))
            .build());
    afterCommit(() -> publishInstanceEvent(environmentId, "instance.terminated", saved, actorId));
    return ProcessInstanceMapper.toResponse(saved);
  }

  // ============================================================
  // 5. UPDATE VARIABLE
  // ============================================================
  @Override
  public VariableOverrideResponse updateVariable(
      UUID environmentId, UUID instanceId, UpdateVariableRequest request, UUID actorId) {
    ProcessInstanceEntity instance = loadOrThrow(environmentId, instanceId);
    // HTTP concerns: confirm + reason (entity không có method cho op này)
    highRiskPolicy.requireConfirmed(request.confirm());
    highRiskPolicy.requireValidReason(request.reason());
    // State check — instance phải đang active
    if (instance.isEnded()) {
      throw BusinessException.of(
          ErrorCode.INSTANCE_ALREADY_ENDED, "Process instance has already ended");
    }
    zeebe.setVariable(
        instance.getZeebeProcessInstanceKey(),
        request.variableName(),
        request.newValue(),
        request.scopeElementInstanceKey());
    auditLog.write(
        AppendAuditLogRequest.forCurrentActorAction(
            environmentId,
            "instance.variable_update",
            RESOURCE_TYPE,
            instance.getId().toString(),
            null,
            null,
            null,
            request.reason()));
    timeline.append(
        AppendTimelineEventRequest.builder()
            .processInstanceId(instance.getId())
            .environmentId(environmentId)
            .occurredAt(clock.now())
            .eventType(TimelineEventType.VARIABLE_OVERRIDDEN)
            .source(TimelineEventSource.CORE)
            .actorId(actorId)
            .elementInstanceKey(request.scopeElementInstanceKey())
            .variablesEmitted(Map.of(request.variableName(), request.newValue()))
            .metadata(Map.of("reason", request.reason() == null ? "" : request.reason()))
            .build());
    return new VariableOverrideResponse(request.variableName(), request.newValue(), clock.now());
  }

  // ============================================================
  // 6. MOVE TOKEN
  // ============================================================
  @Override
  public MoveTokenResponse moveToken(
      UUID environmentId, UUID instanceId, MoveTokenRequest request, UUID actorId) {
    ProcessInstanceEntity instance = loadOrThrow(environmentId, instanceId);
    highRiskPolicy.requireConfirmed(request.confirm());
    highRiskPolicy.requireValidReason(request.reason());
    if (instance.isEnded()) {
      throw BusinessException.of(
          ErrorCode.INSTANCE_ALREADY_ENDED, "Process instance has already ended");
    }
    zeebeModification.moveToken(
        instance.getZeebeProcessInstanceKey(),
        request.fromElementInstanceKey(),
        request.toElementId(),
        Boolean.TRUE.equals(request.cancelCurrentToken()));
    auditLog.write(
        AppendAuditLogRequest.forCurrentActorAction(
            environmentId,
            "instance.token_move",
            RESOURCE_TYPE,
            instance.getId().toString(),
            null,
            null,
            null,
            request.reason()));
    timeline.append(
        AppendTimelineEventRequest.builder()
            .processInstanceId(instance.getId())
            .environmentId(environmentId)
            .occurredAt(clock.now())
            .eventType(TimelineEventType.TOKEN_MOVED)
            .source(TimelineEventSource.CORE)
            .actorId(actorId)
            .elementInstanceKey(request.fromElementInstanceKey())
            .elementId(request.toElementId())
            .metadata(
                Map.of(
                    "fromElementId",
                    request.fromElementId() == null ? "" : request.fromElementId(),
                    "toElementId",
                    request.toElementId() == null ? "" : request.toElementId(),
                    "cancelCurrentToken",
                    Boolean.TRUE.equals(request.cancelCurrentToken())))
            .build());
    return new MoveTokenResponse(
        request.fromElementInstanceKey(),
        request.fromElementId(),
        request.toElementId(),
        clock.now());
  }

  // ============================================================
  // 7. PREVIEW BULK TERMINATE
  // ============================================================
  @Override
  public BulkTerminatePreviewResponse previewBulkTerminate(
      UUID environmentId, BulkTerminatePreviewRequest request) {
    // Code cũ trả placeholder — chưa implement count thật
    return new BulkTerminatePreviewResponse(0, false);
  }

  // ============================================================
  // 8. BULK TERMINATE
  // ============================================================
  @Override
  public BulkTerminateResultResponse bulkTerminate(
      UUID environmentId, BulkTerminateRequest request, UUID actorId) {
    bulkPolicy.validate(0, Boolean.TRUE.equals(request.confirm()), request.reason());
    UUID jobId = backgroundJobs.enqueueBulkTerminate(environmentId, request.reason(), actorId);
    return new BulkTerminateResultResponse("async", 0, null, jobId);
  }

  // ============================================================
  // PRIVATE — LOAD
  // ============================================================
  private ProcessInstanceEntity loadOrThrow(UUID environmentId, UUID instanceId) {
    return repo.findByIdAndEnvironmentId(instanceId, environmentId)
        .orElseThrow(
            () -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND, "Process instance not found"));
  }

  // ============================================================
  // PRIVATE — PERMISSION
  // ============================================================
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
      if (!servicePermissions.isGranted(actor.id(), definition.processDefinitionId())) {
        throw BusinessException.of(
            ErrorCode.SERVICE_NOT_AUTHORIZED,
            "Service is not authorized to start process '"
                + definition.processKey()
                + "'. Contact process owner to grant "
                + "service_process_permission for this service.");
      }
      return;
    }
    throw BusinessException.of(
        ErrorCode.ACCESS_DENIED,
        "Unsupported actor type for starting process instance: " + actor.actorType());
  }

  // ============================================================
  // PRIVATE — VARIABLES
  // ============================================================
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

  private static void afterCommit(Runnable r) {
    if (TransactionSynchronizationManager.isSynchronizationActive()) {
      TransactionSynchronizationManager.registerSynchronization(
          new TransactionSynchronization() {
            @Override
            public void afterCommit() {
              r.run();
            }
          });
    } else {
      r.run();
    }
  }

  private void publishInstanceStartedEvent(
      UUID environmentId,
      ProcessInstanceEntity instance,
      UUID processDefinitionId,
      String processKey,
      UUID teamId,
      String businessKey,
      UUID actorId) {
    Instant occurredAt = clock.now();
    UUID sourceEventId =
        createInstanceEventSourceId(environmentId, instance, "instance.started", occurredAt);
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("instanceId", instance.getId());
    putIfNotBlank(data, "processKey", processKey);
    putIfNotBlank(data, "businessKey", businessKey);
    putIfNotNull(data, "status", instance.getStatus());
    putIfNotNull(data, "startTime", instance.getStartTime());
    putIfNotNull(data, "actorId", actorId);
    publishOutboundWebhook(
        new OutboundWebhookMessage(
            sourceEventId,
            environmentId,
            "instance.started",
            "1.0",
            instance.getId(),
            processDefinitionId,
            teamId,
            instance.getId().toString(),
            Map.copyOf(data),
            occurredAt),
        instance.getId());
  }

  private void publishInstanceEvent(
      UUID environmentId, String eventType, ProcessInstanceEntity instance, UUID actorId) {
    Instant occurredAt = clock.now();
    UUID sourceEventId =
        createInstanceEventSourceId(environmentId, instance, eventType, occurredAt);
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("instanceId", instance.getId());
    putIfNotBlank(data, "processKey", instance.getProcessKey());
    putIfNotNull(data, "status", instance.getStatus());
    putIfNotNull(data, "startTime", instance.getStartTime());
    putIfNotNull(data, "endTime", instance.getEndTime());
    putIfNotNull(data, "actorId", actorId);
    publishOutboundWebhook(
        new OutboundWebhookMessage(
            sourceEventId,
            environmentId,
            eventType,
            "1.0",
            instance.getId(),
            instance.getProcessDefinitionId(),
            null,
            instance.getId().toString(),
            Map.copyOf(data),
            occurredAt),
        instance.getId());
  }

  private UUID createInstanceEventSourceId(
      UUID environmentId, ProcessInstanceEntity instance, String eventType, Instant occurredAt) {
    String source =
        "process-instance-command"
            + "|"
            + environmentId
            + "|"
            + instance.getId()
            + "|"
            + eventType
            + "|"
            + Objects.toString(instance.getStatus(), "")
            + "|"
            + occurredAt;
    return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8));
  }

  private void publishOutboundWebhook(OutboundWebhookMessage message, UUID instanceId) {
    try {
      outboundWebhookPublisher.publish(message);
    } catch (RuntimeException exception) {
      log.warn(
          "outbound_webhook_publish_failed event={} instanceId={} sourceEventId={} error={}",
          message.eventType(),
          instanceId,
          message.sourceEventId(),
          exception.getMessage());
    }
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
}

package com.workflowplatform.core.usertask.service.impl;

import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher;
import com.workflowplatform.core.outboundwebhook.service.OutboundWebhookPublisher.OutboundWebhookMessage;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.usertask.dto.request.AssignUserTaskRequest;
import com.workflowplatform.core.usertask.dto.request.CompleteUserTaskRequest;
import com.workflowplatform.core.usertask.dto.response.UserTaskDetailResponse;
import com.workflowplatform.core.usertask.entity.UserTaskEntity;
import com.workflowplatform.core.usertask.integration.UserTaskAuditPort;
import com.workflowplatform.core.usertask.integration.ZeebeUserTaskCommandPort;
import com.workflowplatform.core.usertask.mapper.UserTaskMapper;
import com.workflowplatform.core.usertask.policy.UserTaskReadScopePolicy;
import com.workflowplatform.core.usertask.repository.UserTaskRepository;
import com.workflowplatform.core.usertask.service.UserTaskCommandService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class UserTaskCommandServiceImpl implements UserTaskCommandService {
  private final UserTaskRepository repo;
  private final ZeebeUserTaskCommandPort zeebe;
  private final UserTaskAuditPort audit;
  private final UserTaskReadScopePolicy scopePolicy;
  private final ClockPort clock;
  private final OutboundWebhookPublisher outboundWebhookPublisher;

  // ============================================================
  // 1. ASSIGN
  // ============================================================
  @Override
  public UserTaskDetailResponse assign(
      UUID environmentId, UUID userTaskId, AssignUserTaskRequest request, ActorPrincipal actor) {
    Objects.requireNonNull(request, "request");
    scopePolicy.validateWritable(actor.isPlatformAdmin(), actor.teamScopeIds());
    UserTaskEntity entity = loadOrThrow(environmentId, userTaskId);
    // Entity validate + mutate
    entity.assignTo(request.assignee(), clock.now());
    // Zeebe side effect
    zeebe.assign(entity.getZeebeUserTaskKey(), request.assignee());
    // KHÔNG save. State cập nhật qua UserTaskReducer khi Zeebe phát event.
    audit.recordAssigned(environmentId, entity, request.reason());
    tryPublish(environmentId, "usertask.claimed", entity, actor.id());
    return UserTaskMapper.toDetail(entity);
  }

  // ============================================================
  // 2. CLAIM
  // ============================================================
  @Override
  public UserTaskDetailResponse claim(UUID environmentId, UUID userTaskId, ActorPrincipal actor) {
    scopePolicy.validateWritable(actor.isPlatformAdmin(), actor.teamScopeIds());
    UserTaskEntity entity = loadOrThrow(environmentId, userTaskId);
    String claimer = actor.email();
    // Entity validate + mutate (throw nếu đã có assignee)
    entity.claimBy(claimer, clock.now());
    // Zeebe side effect
    zeebe.claim(entity.getZeebeUserTaskKey(), claimer);
    audit.recordClaimed(environmentId, entity, null);
    tryPublish(environmentId, "usertask.claimed", entity, actor.id());
    return UserTaskMapper.toDetail(entity);
  }

  // ============================================================
  // 3. UNCLAIM
  // ============================================================
  @Override
  public UserTaskDetailResponse unclaim(UUID environmentId, UUID userTaskId, ActorPrincipal actor) {
    scopePolicy.validateWritable(actor.isPlatformAdmin(), actor.teamScopeIds());
    UserTaskEntity entity = loadOrThrow(environmentId, userTaskId);
    // Entity validate + mutate (throw nếu chưa claim)
    entity.unclaim();
    // Zeebe side effect
    zeebe.unclaim(entity.getZeebeUserTaskKey());
    audit.recordUnclaimed(environmentId, entity, null);
    return UserTaskMapper.toDetail(entity);
  }

  // ============================================================
  // 4. COMPLETE
  // ============================================================
  @Override
  public UserTaskDetailResponse complete(
      UUID environmentId, UUID userTaskId, CompleteUserTaskRequest request, ActorPrincipal actor) {
    Objects.requireNonNull(request, "request");
    scopePolicy.validateWritable(actor.isPlatformAdmin(), actor.teamScopeIds());
    UserTaskEntity entity = loadOrThrow(environmentId, userTaskId);
    Instant now = clock.now();
    // Entity validate + mutate
    entity.complete(request.variables(), now);
    // Zeebe side effect
    zeebe.complete(entity.getZeebeUserTaskKey(), request.variables(), request.action());
    audit.recordCompleted(environmentId, entity, request.reason());
    tryPublish(environmentId, "usertask.completed", entity, actor.id());
    return UserTaskMapper.toDetail(entity);
  }

  // ============================================================
  // PRIVATE
  // ============================================================
  private UserTaskEntity loadOrThrow(UUID environmentId, UUID userTaskId) {
    return repo.findByIdAndEnvironmentId(userTaskId, environmentId)
        .orElseThrow(
            () -> BusinessException.of(ErrorCode.USER_TASK_NOT_FOUND, "User task not found"));
  }

  private void tryPublish(UUID environmentId, String eventType, UserTaskEntity task, UUID actorId) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(eventType, "eventType is required");
    Objects.requireNonNull(task, "task is required");
    Instant occurredAt = clock.now();
    UUID sourceEventId = createWebhookSourceEventId(environmentId, eventType, task, occurredAt);
    OutboundWebhookMessage message =
        new OutboundWebhookMessage(
            sourceEventId,
            environmentId,
            eventType,
            "1.0",
            resolveAggregateId(task),
            null,
            null,
            resolveCorrelationKey(task),
            buildWebhookEventData(task, actorId),
            occurredAt);
    try {
      outboundWebhookPublisher.publish(message);
    } catch (RuntimeException exception) {
      log.warn(
          "outbound_webhook_publish_failed event={} userTaskId={} sourceEventId={} error={}",
          eventType,
          task.getId(),
          sourceEventId,
          exception.getMessage());
    }
  }

  private UUID createWebhookSourceEventId(
      UUID environmentId, String eventType, UserTaskEntity task, Instant occurredAt) {
    String source =
        "user-task-command"
            + "|"
            + environmentId
            + "|"
            + task.getId()
            + "|"
            + eventType
            + "|"
            + Objects.toString(task.getState(), "")
            + "|"
            + Objects.toString(task.getAssignee(), "")
            + "|"
            + occurredAt;
    return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8));
  }

  private UUID resolveAggregateId(UserTaskEntity task) {
    if (task.getProcessInstanceId() != null) {
      return task.getProcessInstanceId();
    }
    return task.getId();
  }

  private String resolveCorrelationKey(UserTaskEntity task) {
    if (task.getProcessInstanceId() != null) {
      return task.getProcessInstanceId().toString();
    }
    return task.getId().toString();
  }

  private Map<String, Object> buildWebhookEventData(UserTaskEntity task, UUID actorId) {
    Map<String, Object> data = new LinkedHashMap<>();
    putIfNotNull(data, "userTaskId", task.getId());
    putIfNotNull(data, "processInstanceId", task.getProcessInstanceId());
    putIfNotBlank(data, "bpmnElementId", task.getBpmnElementId());
    putIfNotBlank(data, "bpmnProcessId", task.getBpmnProcessId());
    putIfNotNull(data, "state", task.getState());
    putIfNotBlank(data, "assignee", task.getAssignee());
    putIfNotNull(data, "actorId", actorId);
    return Map.copyOf(data);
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

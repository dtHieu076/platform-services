package com.workflowplatform.core.usertask.service.impl;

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
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserTaskCommandServiceImpl implements UserTaskCommandService {

  private final UserTaskRepository repo;
  private final ZeebeUserTaskCommandPort zeebe;
  private final UserTaskAuditPort audit;
  private final UserTaskReadScopePolicy scopePolicy;
  private final ClockPort clock;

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
}

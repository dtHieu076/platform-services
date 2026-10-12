package com.workflowplatform.core.usertask.service.impl;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.usertask.dto.request.ListUserTasksRequest;
import com.workflowplatform.core.usertask.dto.request.LookupUserTasksRequest;
import com.workflowplatform.core.usertask.dto.response.UserTaskDetailResponse;
import com.workflowplatform.core.usertask.dto.response.UserTaskListItemResponse;
import com.workflowplatform.core.usertask.dto.response.UserTaskLookupResponse;
import com.workflowplatform.core.usertask.dto.response.UserTaskPageResponse;
import com.workflowplatform.core.usertask.entity.UserTaskEntity;
import com.workflowplatform.core.usertask.mapper.UserTaskMapper;
import com.workflowplatform.core.usertask.policy.UserTaskReadScopePolicy;
import com.workflowplatform.core.usertask.repository.UserTaskRepository;
import com.workflowplatform.core.usertask.repository.specification.UserTaskSpecification;
import com.workflowplatform.core.usertask.service.UserTaskQueryService;
import java.util.List;
import java.util.Objects;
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
public class UserTaskQueryServiceImpl implements UserTaskQueryService {

  private final UserTaskRepository repo;
  private final UserTaskReadScopePolicy scopePolicy;

  // ============================================================
  // 1. LIST
  // ============================================================

  @Override
  public UserTaskPageResponse list(
      UUID environmentId, ListUserTasksRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request is required");
    Objects.requireNonNull(actor, "actor is required");

    scopePolicy.validateReadable(actor.isPlatformAdmin(), actor.teamScopeIds());

    var pageable =
        PageRequest.of(
            request.safePage() - 1,
            request.safePageSize(),
            buildSort(request.safeSortBy(), request.safeSortDir()));

    var spec = UserTaskSpecification.list(environmentId, request);
    Page<UserTaskEntity> page = repo.findAll(spec, pageable);

    List<UserTaskListItemResponse> items =
        page.getContent().stream().map(UserTaskMapper::toListItem).toList();

    return new UserTaskPageResponse(
        items, page.getTotalElements(), request.safePage(), request.safePageSize());
  }

  // ============================================================
  // 2. DETAIL
  // ============================================================

  @Override
  public UserTaskDetailResponse detail(UUID environmentId, UUID userTaskId, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(userTaskId, "userTaskId is required");
    Objects.requireNonNull(actor, "actor is required");

    scopePolicy.validateReadable(actor.isPlatformAdmin(), actor.teamScopeIds());

    return repo.findByIdAndEnvironmentId(userTaskId, environmentId)
        .map(UserTaskMapper::toDetail)
        .orElseThrow(
            () -> BusinessException.of(ErrorCode.USER_TASK_NOT_FOUND, "User task not found"));
  }

  // ============================================================
  // 3. LOOKUP
  // ============================================================

  @Override
  public List<UserTaskLookupResponse> lookup(
      UUID environmentId, LookupUserTasksRequest request, ActorPrincipal actor) {

    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(request, "request is required");
    Objects.requireNonNull(actor, "actor is required");

    scopePolicy.validateReadable(actor.isPlatformAdmin(), actor.teamScopeIds());

    int limit = request.safeLimit();
    var pageable = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt"));

    var spec = UserTaskSpecification.lookup(environmentId, request);
    return repo.findAll(spec, pageable).getContent().stream()
        .map(UserTaskMapper::toLookup)
        .toList();
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private Sort buildSort(String sortBy, String sortDir) {
    Sort.Direction direction =
        "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
    return Sort.by(direction, sortBy);
  }
}

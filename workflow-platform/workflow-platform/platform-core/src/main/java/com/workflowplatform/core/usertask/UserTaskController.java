package com.workflowplatform.core.usertask;

import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.PageResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import com.workflowplatform.core.usertask.dto.request.AssignUserTaskRequest;
import com.workflowplatform.core.usertask.dto.request.CompleteUserTaskRequest;
import com.workflowplatform.core.usertask.dto.request.ListUserTasksRequest;
import com.workflowplatform.core.usertask.dto.request.LookupUserTasksRequest;
import com.workflowplatform.core.usertask.dto.response.UserTaskDetailResponse;
import com.workflowplatform.core.usertask.dto.response.UserTaskListItemResponse;
import com.workflowplatform.core.usertask.dto.response.UserTaskLookupResponse;
import com.workflowplatform.core.usertask.dto.response.UserTaskPageResponse;
import com.workflowplatform.core.usertask.service.UserTaskCommandService;
import com.workflowplatform.core.usertask.service.UserTaskQueryService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/user-tasks")
@RequiredArgsConstructor
public class UserTaskController {

  private final UserTaskQueryService queryService;
  private final UserTaskCommandService commandService;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  // ============================================================
  // QUERY
  // ============================================================

  @GetMapping
  public ResponseEntity<PageResponse<UserTaskListItemResponse>> list(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(required = false) String state,
      @RequestParam(required = false) String assignee,
      @RequestParam(required = false) UUID processInstanceId,
      @RequestParam(required = false) String bpmnProcessId,
      @RequestParam(required = false) String bpmnElementId,
      @RequestParam(required = false) Instant dueBefore,
      @RequestParam(defaultValue = "createdAt") String sortBy,
      @RequestParam(defaultValue = "desc") String sortDir) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    ListUserTasksRequest request =
        new ListUserTasksRequest(
            page,
            pageSize,
            state,
            assignee,
            processInstanceId,
            bpmnProcessId,
            bpmnElementId,
            dueBefore,
            sortBy,
            sortDir);

    UserTaskPageResponse result = queryService.list(environmentId, request, actor);

    return ResponseEntity.ok(
        PageResponse.of(result.items(), result.page(), result.pageSize(), result.totalItems()));
  }

  @GetMapping("/lookup")
  public ResponseEntity<List<UserTaskLookupResponse>> lookup(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(required = false) UUID processInstanceId,
      @RequestParam(required = false) String assignee,
      @RequestParam(required = false) String state,
      @RequestParam(defaultValue = "20") int limit) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    LookupUserTasksRequest request =
        new LookupUserTasksRequest(processInstanceId, assignee, state, limit);

    return ResponseEntity.ok(queryService.lookup(environmentId, request, actor));
  }

  @GetMapping("/{id}")
  public ResponseEntity<UserTaskDetailResponse> detail(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(queryService.detail(environmentId, id, actor));
  }

  // ============================================================
  // COMMAND
  // ============================================================

  @PatchMapping("/{id}/assignee")
  public ResponseEntity<UserTaskDetailResponse> assign(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody AssignUserTaskRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(commandService.assign(environmentId, id, request, actor));
  }

  @PostMapping("/{id}/claim")
  public ResponseEntity<UserTaskDetailResponse> claim(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(commandService.claim(environmentId, id, actor));
  }

  @PostMapping("/{id}/unclaim")
  public ResponseEntity<UserTaskDetailResponse> unclaim(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(commandService.unclaim(environmentId, id, actor));
  }

  @PostMapping("/{id}/complete")
  public ResponseEntity<UserTaskDetailResponse> complete(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @Valid @RequestBody CompleteUserTaskRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(commandService.complete(environmentId, id, request, actor));
  }
}

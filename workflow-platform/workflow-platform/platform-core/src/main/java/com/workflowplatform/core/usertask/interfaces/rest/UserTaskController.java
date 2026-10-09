package com.workflowplatform.core.usertask.interfaces.rest;

import com.workflowplatform.core.usertask.application.command.ClaimUserTaskCommand;
import com.workflowplatform.core.usertask.application.command.UnclaimUserTaskCommand;
import com.workflowplatform.core.usertask.application.port.in.AssignUserTaskUseCase;
import com.workflowplatform.core.usertask.application.port.in.ClaimUserTaskUseCase;
import com.workflowplatform.core.usertask.application.port.in.CompleteUserTaskUseCase;
import com.workflowplatform.core.usertask.application.port.in.GetUserTaskByIdUseCase;
import com.workflowplatform.core.usertask.application.port.in.ListUserTasksUseCase;
import com.workflowplatform.core.usertask.application.port.in.LookupUserTasksUseCase;
import com.workflowplatform.core.usertask.application.port.in.UnclaimUserTaskUseCase;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import com.workflowplatform.core.usertask.application.view.UserTaskLookupView;
import com.workflowplatform.core.usertask.application.view.UserTaskPageView;
import com.workflowplatform.core.usertask.interfaces.rest.mapper.UserTaskRestMapper;
import com.workflowplatform.core.usertask.interfaces.rest.request.AssignUserTaskRequest;
import com.workflowplatform.core.usertask.interfaces.rest.request.CompleteUserTaskRequest;
import com.workflowplatform.core.usertask.interfaces.rest.request.ListUserTasksRequest;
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

  private final ListUserTasksUseCase listUserTasks;
  private final GetUserTaskByIdUseCase getUserTaskById;
  private final LookupUserTasksUseCase lookupUserTasks;
  private final AssignUserTaskUseCase assignUserTask;
  private final ClaimUserTaskUseCase claimUserTask;
  private final UnclaimUserTaskUseCase unclaimUserTask;
  private final CompleteUserTaskUseCase completeUserTask;
  private final UserTaskRestMapper mapper;

  @GetMapping
  public ResponseEntity<UserTaskPageView> list(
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
    var request =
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
    return ResponseEntity.ok(listUserTasks.execute(mapper.toQuery(environment, request)));
  }

  @GetMapping("/lookup")
  public ResponseEntity<List<UserTaskLookupView>> lookup(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(required = false) UUID processInstanceId,
      @RequestParam(required = false) String assignee,
      @RequestParam(required = false) String state,
      @RequestParam(defaultValue = "20") int limit) {
    return ResponseEntity.ok(
        lookupUserTasks.execute(
            mapper.toLookupQuery(environment, processInstanceId, assignee, state, limit)));
  }

  @GetMapping("/{id}")
  public ResponseEntity<UserTaskDetailView> detail(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    return ResponseEntity.ok(getUserTaskById.execute(mapper.toQuery(environment, id)));
  }

  @PatchMapping("/{id}/assignee")
  public ResponseEntity<UserTaskDetailView> assign(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody AssignUserTaskRequest request) {
    return ResponseEntity.ok(assignUserTask.execute(mapper.toCommand(environment, id, request)));
  }

  @PostMapping("/{id}/claim")
  public ResponseEntity<UserTaskDetailView> claim(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    return ResponseEntity.ok(
        claimUserTask.execute(new ClaimUserTaskCommand(environment, id, null)));
  }

  @PostMapping("/{id}/unclaim")
  public ResponseEntity<UserTaskDetailView> unclaim(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    return ResponseEntity.ok(
        unclaimUserTask.execute(new UnclaimUserTaskCommand(environment, id, null)));
  }

  @PostMapping("/{id}/complete")
  public ResponseEntity<UserTaskDetailView> complete(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody CompleteUserTaskRequest request) {
    return ResponseEntity.ok(completeUserTask.execute(mapper.toCommand(environment, id, request)));
  }
}

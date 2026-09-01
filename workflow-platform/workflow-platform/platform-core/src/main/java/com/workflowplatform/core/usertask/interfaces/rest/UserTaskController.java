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
import com.workflowplatform.core.usertask.interfaces.rest.mapper.UserTaskRestMapper;
import com.workflowplatform.core.usertask.interfaces.rest.request.AssignUserTaskRequest;
import com.workflowplatform.core.usertask.interfaces.rest.request.CompleteUserTaskRequest;
import com.workflowplatform.core.usertask.interfaces.rest.request.ListUserTasksRequest;
import java.time.Instant;
import java.util.UUID;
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
public class UserTaskController {
    private final ListUserTasksUseCase listUserTasks;
    private final GetUserTaskByIdUseCase getUserTaskById;
    private final LookupUserTasksUseCase lookupUserTasks;
    private final AssignUserTaskUseCase assignUserTask;
    private final ClaimUserTaskUseCase claimUserTask;
    private final UnclaimUserTaskUseCase unclaimUserTask;
    private final CompleteUserTaskUseCase completeUserTask;
    private final UserTaskRestMapper mapper;

    public UserTaskController(ListUserTasksUseCase listUserTasks, GetUserTaskByIdUseCase getUserTaskById,
        LookupUserTasksUseCase lookupUserTasks, AssignUserTaskUseCase assignUserTask, ClaimUserTaskUseCase claimUserTask,
        UnclaimUserTaskUseCase unclaimUserTask, CompleteUserTaskUseCase completeUserTask, UserTaskRestMapper mapper) {
        this.listUserTasks = listUserTasks;
        this.getUserTaskById = getUserTaskById;
        this.lookupUserTasks = lookupUserTasks;
        this.assignUserTask = assignUserTask;
        this.claimUserTask = claimUserTask;
        this.unclaimUserTask = unclaimUserTask;
        this.completeUserTask = completeUserTask;
        this.mapper = mapper;
    }

    @GetMapping
    public ResponseEntity<?> list(@RequestHeader("X-Environment") String environment,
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
        var request = new ListUserTasksRequest(page, pageSize, state, assignee, processInstanceId, bpmnProcessId, bpmnElementId, dueBefore, sortBy, sortDir);
        return ResponseEntity.ok(mapper.toResponse(listUserTasks.execute(mapper.toQuery(environment, request))));
    }

    @GetMapping("/lookup")
    public ResponseEntity<?> lookup(@RequestHeader("X-Environment") String environment,
        @RequestParam(required = false) UUID processInstanceId,
        @RequestParam(required = false) String assignee,
        @RequestParam(required = false) String state,
        @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(lookupUserTasks.execute(mapper.toLookupQuery(environment, processInstanceId, assignee, state, limit)).stream().map(mapper::toResponse).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> detail(@RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        return ResponseEntity.ok(mapper.toResponse(getUserTaskById.execute(mapper.toQuery(environment, id))));
    }

    @PatchMapping("/{id}/assignee")
    public ResponseEntity<?> assign(@RequestHeader("X-Environment") String environment, @PathVariable UUID id, @RequestBody AssignUserTaskRequest request) {
        return ResponseEntity.ok(mapper.toResponse(assignUserTask.execute(mapper.toCommand(environment, id, request))));
    }

    @PostMapping("/{id}/claim")
    public ResponseEntity<?> claim(@RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        return ResponseEntity.ok(mapper.toResponse(claimUserTask.execute(new ClaimUserTaskCommand(environment, id, null))));
    }

    @PostMapping("/{id}/unclaim")
    public ResponseEntity<?> unclaim(@RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        return ResponseEntity.ok(mapper.toResponse(unclaimUserTask.execute(new UnclaimUserTaskCommand(environment, id, null))));
    }

    @PostMapping("/{id}/complete")
    public ResponseEntity<?> complete(@RequestHeader("X-Environment") String environment, @PathVariable UUID id, @RequestBody CompleteUserTaskRequest request) {
        return ResponseEntity.ok(mapper.toResponse(completeUserTask.execute(mapper.toCommand(environment, id, request))));
    }
}

package com.workflowplatform.core.usertask;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.usertask.dto.AssignUserTaskRequest;
import com.workflowplatform.core.usertask.dto.CompleteUserTaskRequest;
import com.workflowplatform.core.usertask.dto.UserTaskResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/user-tasks")
@RequiredArgsConstructor
@Tag(name = "User Task", description = "Headless APIs for managing BPMN User Tasks (C8 standard)")
public class UserTaskController {

    private final UserTaskService userTaskService;

    @Operation(summary = "List user tasks", description = "Query tasks matching assignee, state, or candidateGroup with pagination")
    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER', 'ROLE_OPERATOR', 'ROLE_VIEWER')")
    public ResponseEntity<PageResponse<UserTaskResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize,
            @RequestParam(value = "assignee", required = false) String assignee,
            @RequestParam(value = "candidateGroup", required = false) String candidateGroup,
            @RequestParam(value = "bpmnProcessId", required = false) String bpmnProcessId,
            @RequestParam(value = "state", required = false) String state) {
        // Step 1: Execute paginated dynamic query.
        PageResponse<UserTaskResponse> response = userTaskService.list(environment, page, pageSize, assignee, candidateGroup, bpmnProcessId, state);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get user task by key", description = "Retrieve a single user task shadow record using its Zeebe key")
    @GetMapping("/{userTaskKey}")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER', 'ROLE_OPERATOR', 'ROLE_VIEWER')")
    public ResponseEntity<ApiResponse<UserTaskResponse>> getByZeebeKey(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("userTaskKey") Long userTaskKey) {
        // Step 1: Query single user task details.
        UserTaskResponse response = userTaskService.getByZeebeKey(environment, userTaskKey);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Claim a user task", description = "Assign the task to a specific assignee, preventing others from claiming it")
    @PostMapping("/{userTaskKey}/claim")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER', 'ROLE_OPERATOR')")
    public ResponseEntity<ApiResponse<UserTaskResponse>> claim(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("userTaskKey") Long userTaskKey,
            @Valid @RequestBody AssignUserTaskRequest request) {
        // Step 1: Execute task assignment claim.
        UserTaskResponse response = userTaskService.claim(environment, userTaskKey, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Unclaim a user task", description = "Remove the assignee from the task, making it available for others again")
    @PostMapping("/{userTaskKey}/unclaim")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER', 'ROLE_OPERATOR')")
    public ResponseEntity<ApiResponse<UserTaskResponse>> unclaim(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("userTaskKey") Long userTaskKey,
            @Valid @RequestBody AssignUserTaskRequest request) {
        // Step 1: Revoke task assignment.
        UserTaskResponse response = userTaskService.unclaim(environment, userTaskKey, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Complete a user task", description = "Complete the task, submitting decision variables to advance the process")
    @PostMapping("/{userTaskKey}/complete")
    @PreAuthorize("hasAnyRole('ROLE_PLATFORM_ADMIN', 'ROLE_PROCESS_OWNER', 'ROLE_OPERATOR')")
    public ResponseEntity<ApiResponse<UserTaskResponse>> complete(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("userTaskKey") Long userTaskKey,
            @Valid @RequestBody CompleteUserTaskRequest request) {
        // Step 1: Submit final variables and complete task.
        UserTaskResponse response = userTaskService.complete(environment, userTaskKey, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
package com.workflow_platform.core.task;

import com.workflow_platform.core.task.dto.*;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/sdk")
@RequiredArgsConstructor
@Validated
@Tag(name = "Client SDK Integration", description = "Endpoints called by client SDK/workers. Secure authentication using X-Api-Key is enforced.")
public class SdkController {

    private final SdkService sdkService;

    @PostMapping("/workers/register")
    @ResponseStatus(HttpStatus.OK)
    @Operation(summary = "Register Client Worker", description = "Enables client workers to register polled topic queues, returning verified permissions context.")
    public ApiResponse<RegisterWorkerResponse> registerWorker(@RequestBody @Valid RegisterWorkerRequest request) {
        return ApiResponse.success(sdkService.registerWorker(request));
    }

    @GetMapping("/tasks/fetch")
    @Operation(summary = "Fetch and Lock Tasks", description = "Allows worker instances to fetch eligible pending tasks. Includes long-polling support.")
    public ApiResponse<FetchTasksResponse> fetchTasks(
            @RequestParam String workerId,
            @RequestParam List<String> topicNames,
            @RequestParam(required = false) Integer maxJobs,
            @RequestParam(required = false) Integer lockDurationMs,
            @RequestParam(required = false) Integer longPollMs) {
        return ApiResponse.success(sdkService.fetchTasks(workerId, topicNames, maxJobs, lockDurationMs, longPollMs));
    }

    @PostMapping("/tasks/{taskId}/complete")
    @Operation(summary = "Complete External Task", description = "Submits task processing results and unlocks variables to propagate changes in BPMN process flow.")
    public ApiResponse<Void> completeTask(
            @PathVariable String taskId,
            @RequestBody @Valid CompleteTaskRequest request) {
        sdkService.completeTask(taskId, request);
        return ApiResponse.success(null);
    }

    @PostMapping("/tasks/{taskId}/fail")
    @Operation(summary = "Report Task Execution Failure", description = "Logs technical exceptions or networking timeouts. Retries remaining will decrements by 1.")
    public ApiResponse<Void> failTask(
            @PathVariable String taskId,
            @RequestBody @Valid FailTaskRequest request) {
        sdkService.failTask(taskId, request);
        return ApiResponse.success(null);
    }

    @PostMapping("/tasks/{taskId}/bpmn-error")
    @Operation(summary = "Throw Business BPMN Error", description = "Throws a domain specific error code which triggers a BPMN Error Boundary Event branch path.")
    public ApiResponse<Void> throwBpmnError(
            @PathVariable String taskId,
            @RequestBody @Valid ThrowBpmnErrorRequest request) {
        sdkService.throwBpmnError(taskId, request);
        return ApiResponse.success(null);
    }

    @PostMapping("/heartbeat")
    @Operation(summary = "Submit Worker Heartbeat", description = "Renews worker registration leases and extends lock durations on tasks currently being handled.")
    public ApiResponse<HeartbeatResponse> heartbeat(@RequestBody @Valid HeartbeatRequest request) {
        return ApiResponse.success(sdkService.heartbeat(request));
    }
}
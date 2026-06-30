package com.workflow_platform.core.processinstance;

import com.workflow_platform.core.processinstance.dto.*;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/process-instances")
@RequiredArgsConstructor
@Validated
@Tag(name = "Process Instances", description = "Endpoints for instance lifecycle, variables mutation, and tokens direct manipulation")
public class ProcessInstanceController {

    private final ProcessInstanceService processInstanceService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Start Process Instance", description = "Spawns a new active execution of a process definition with initial variables.")
    public ApiResponse<ProcessInstanceResponse> start(@RequestBody @Valid StartProcessInstanceRequest dto) {
        return ApiResponse.success(processInstanceService.start(dto));
    }

    @GetMapping
    @Operation(summary = "List Process Instances", description = "Enables query filters to locate active, completed, or failed workflow execution tracks.")
    public ApiResponse<List<ProcessInstanceResponse>> list(
            @RequestParam(required = false) List<String> status,
            @RequestParam(required = false) UUID processDefinitionId,
            @RequestParam(required = false) String businessKey) {
        return ApiResponse.success(processInstanceService.list(status, processDefinitionId, businessKey));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get Instance Details", description = "Retrieves live execution context, variable map, open incidents, and active activities tree.")
    public ApiResponse<ProcessInstanceDetailResponse> getById(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "true") boolean includeVariables,
            @RequestParam(defaultValue = "true") boolean includeActiveTasks) {
        return ApiResponse.success(processInstanceService.getById(id, includeVariables, includeActiveTasks));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspend Instance", description = "Temporarily halts execution progress of a specific running instance.")
    public ApiResponse<ProcessInstanceResponse> suspend(@PathVariable UUID id) {
        return ApiResponse.success(processInstanceService.suspend(id));
    }

    @PostMapping("/{id}/resume")
    @Operation(summary = "Resume Instance", description = "Resumes a suspended instance back into the running state.")
    public ApiResponse<ProcessInstanceResponse> resume(@PathVariable UUID id) {
        return ApiResponse.success(processInstanceService.resume(id));
    }

    @PostMapping("/{id}/terminate")
    @Operation(summary = "Terminate Instance", description = "Permanently cancels execution of an instance and terminates active tasks.")
    public ApiResponse<Void> terminate(
            @PathVariable UUID id,
            @RequestBody @Valid TerminateProcessInstanceRequest request) {
        processInstanceService.terminate(id, request.getReason());
        return ApiResponse.success(null);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Get Audit Trail History", description = "Queries complete step-by-step audit record of execution paths, variable edits, and admin interventions.")
    public ApiResponse<ProcessInstanceHistoryResponse> getHistory(@PathVariable UUID id) {
        return ApiResponse.success(processInstanceService.getHistory(id));
    }

    @PutMapping("/{id}/variables")
    @Operation(summary = "Override Instance Variable", description = "Allows emergency override of a variables' value in the running execution context.")
    public ApiResponse<Object> updateVariable(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateVariableRequest request) {
        return ApiResponse.success(processInstanceService.updateVariable(id, request));
    }

    @PostMapping("/{id}/move-token")
    @Operation(summary = "Move Activity Token", description = "Directly modifies execution state by cancelling active tokens and initializing new ones at other activities.")
    public ApiResponse<Object> moveToken(
            @PathVariable UUID id,
            @RequestBody @Valid MoveTokenRequest request) {
        return ApiResponse.success(processInstanceService.moveToken(id, request));
    }
}
package com.yourplatform.core.processinstance;

import com.yourplatform.core.common.response.ApiResponse;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.processinstance.dto.MoveTokenRequest;
import com.yourplatform.core.processinstance.dto.ProcessInstanceDetailResponse;
import com.yourplatform.core.processinstance.dto.ProcessInstanceHistoryResponse;
import com.yourplatform.core.processinstance.dto.ProcessInstanceListItemResponse;
import com.yourplatform.core.processinstance.dto.ProcessInstanceResponse;
import com.yourplatform.core.processinstance.dto.StartProcessInstanceRequest;
import com.yourplatform.core.processinstance.dto.TerminateProcessInstanceRequest;
import com.yourplatform.core.processinstance.dto.UpdateVariableRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for Process Instance management.
 * Covers UC-13 -> UC-23 (start, list, detail, suspend/resume, terminate,
 * history, variable override and manual token move).
 * Note: caller may be an AdminUI user (Bearer JWT) or a satellite service /
 * external system (X-Api-Key) for the start/get endpoints, per spec section 1.2.
 */
@RestController
@RequestMapping("/api/v1/process-instances")
@RequiredArgsConstructor
@Tag(name = "Process Instance", description = "APIs for managing Zeebe process instances")
public class ProcessInstanceController {

    private final ProcessInstanceService processInstanceService;

    @Operation(summary = "Start a process instance", description = "UC-13 / UC-14: create a new process instance from a process definition")
    @PostMapping
    public ResponseEntity<ApiResponse<ProcessInstanceResponse>> start(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody StartProcessInstanceRequest request) {
        ProcessInstanceResponse response = processInstanceService.start(environment, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "List process instances", description = "UC-15: list instances with status/process/time filters")
    @GetMapping
    public ResponseEntity<PageResponse<ProcessInstanceListItemResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) List<String> status,
            @RequestParam(required = false) UUID processDefinitionId,
            @RequestParam(required = false) String processKey,
            @RequestParam(required = false) String businessKey,
            @RequestParam(required = false) UUID startedByServiceId,
            @RequestParam(required = false) OffsetDateTime startedAfter,
            @RequestParam(required = false) OffsetDateTime startedBefore,
            @RequestParam(required = false) Boolean hasIncident,
            @RequestParam(defaultValue = "start_time") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PageResponse<ProcessInstanceListItemResponse> response = processInstanceService.list(
                environment, page, pageSize, status, processDefinitionId, processKey, businessKey,
                startedByServiceId, startedAfter, startedBefore, hasIncident, sortBy, sortDir);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get process instance detail", description = "UC-16: view current elements, variables, jobs and incidents of an instance")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProcessInstanceDetailResponse>> getById(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "true") Boolean includeVariables,
            @RequestParam(defaultValue = "true") Boolean includeActiveElements) {
        ProcessInstanceDetailResponse response = processInstanceService.getById(environment, id, includeVariables, includeActiveElements);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Suspend a process instance", description = "UC-17: soft-suspend at platform level, Job Gateway stops dispatching jobs for this instance")
    @PostMapping("/{id}/suspend")
    public ResponseEntity<ApiResponse<ProcessInstanceResponse>> suspend(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        ProcessInstanceResponse response = processInstanceService.suspend(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Resume a process instance", description = "UC-18: resume dispatching jobs for a previously suspended instance")
    @PostMapping("/{id}/resume")
    public ResponseEntity<ApiResponse<ProcessInstanceResponse>> resume(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        ProcessInstanceResponse response = processInstanceService.resume(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Terminate a process instance", description = "UC-19: permanently cancel a process instance via Zeebe CancelProcessInstanceCommand")
    @PostMapping("/{id}/terminate")
    public ResponseEntity<ApiResponse<ProcessInstanceResponse>> terminate(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody TerminateProcessInstanceRequest request) {
        ProcessInstanceResponse response = processInstanceService.terminate(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get full execution history", description = "UC-20: full audit trail of elements, variables, incidents and admin actions")
    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponse<ProcessInstanceHistoryResponse>> getHistory(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        ProcessInstanceHistoryResponse response = processInstanceService.getHistory(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Override a running instance variable", description = "UC-21: high-risk operational override, requires confirm=true and a mandatory reason")
    @PutMapping("/{id}/variables")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateVariable(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateVariableRequest request) {
        Map<String, Object> response = processInstanceService.updateVariable(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Manually move an execution token", description = "UC-22: highest-risk use case, moves the token to another BPMN element, requires confirm=true")
    @PostMapping("/{id}/move-token")
    public ResponseEntity<ApiResponse<Map<String, Object>>> moveToken(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody MoveTokenRequest request) {
        Map<String, Object> response = processInstanceService.moveToken(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}

package com.workflow_platform.core.incident;

import com.workflow_platform.core.incident.dto.*;
import com.workflow_platform.core.job.dto.BackgroundJobResponse;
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
@RequestMapping("/api/v1/incidents")
@RequiredArgsConstructor
@Validated
@Tag(name = "Incidents", description = "Endpoints for managing and retrying process execution incidents")
public class IncidentController {

    private final IncidentService incidentService;

    @GetMapping
    @Operation(summary = "List Incidents", description = "Fetches a paginated list of process failures and lock issues based on criteria.")
    public ApiResponse<List<IncidentResponse>> listIncidents(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID processDefinitionId,
            @RequestParam(required = false) UUID topicId,
            @RequestParam(required = false) String incidentType,
            @RequestParam(required = false) String createdAfter,
            @RequestParam(required = false) String createdBefore,
            @RequestParam(defaultValue = "created_at") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.success(incidentService.listIncidents(status, processDefinitionId, topicId, incidentType, createdAfter, createdBefore, sortBy, sortDir, page, pageSize));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get Incident Details", description = "Fetches complete diagnostic information about a specific incident, including comments history and locked task state.")
    public ApiResponse<IncidentDetailResponse> getIncidentById(@PathVariable UUID id) {
        return ApiResponse.success(incidentService.getIncidentById(id));
    }

    @PostMapping("/{id}/retry")
    @Operation(summary = "Retry Incident Manual", description = "Sets remaining retries for the failed task back to 1, instructing Camunda Engine to perform execution again.")
    public ApiResponse<Object> retryIncident(
            @PathVariable UUID id,
            @RequestParam(required = false) String note) {
        return ApiResponse.success(incidentService.retryIncident(id, note));
    }

    @PostMapping("/bulk-retry")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Bulk Retry Incidents", description = "Enqueues an asynchronous bulk-retry job for all open incidents matching the given filter criteria.")
    public ApiResponse<BackgroundJobResponse> bulkRetryIncidents(@RequestBody @Valid BulkRetryIncidentRequest request) {
        return ApiResponse.success(incidentService.bulkRetryIncidents(request));
    }

    @PostMapping("/{id}/resolve")
    @Operation(summary = "Resolve Incident Manually", description = "Closes an incident by marking its operational resolution status as manual. This does not notify Camunda but aids in manual tracking.")
    public ApiResponse<IncidentDetailResponse> resolveIncident(
            @PathVariable UUID id,
            @RequestBody @Valid ResolveIncidentRequest request) {
        return ApiResponse.success(incidentService.resolveIncident(id, request));
    }
}
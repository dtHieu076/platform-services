package com.yourplatform.core.incident;

import com.yourplatform.core.common.response.ApiResponse;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.incident.dto.BulkRetryIncidentRequest;
import com.yourplatform.core.incident.dto.IncidentDetailResponse;
import com.yourplatform.core.incident.dto.IncidentListItemResponse;
import com.yourplatform.core.incident.dto.ResolveIncidentRequest;
import com.yourplatform.core.incident.dto.RetryIncidentRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for Incident management.
 * Covers UC-25 -> UC-29 (list, detail, single retry, bulk retry, manual resolve).
 */
@RestController
@RequestMapping("/api/v1/incidents")
@RequiredArgsConstructor
@Tag(name = "Incident", description = "APIs for managing Zeebe incidents")
public class IncidentController {

    private final IncidentService incidentService;

    @Operation(summary = "List incidents", description = "UC-25: list incidents filtered by status, process, topic and time range")
    @GetMapping
    public ResponseEntity<PageResponse<IncidentListItemResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(defaultValue = "open") String status,
            @RequestParam(required = false) UUID processDefinitionId,
            @RequestParam(required = false) UUID topicId,
            @RequestParam(required = false) String incidentType,
            @RequestParam(required = false) OffsetDateTime createdAfter,
            @RequestParam(required = false) OffsetDateTime createdBefore,
            @RequestParam(defaultValue = "created_at") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PageResponse<IncidentListItemResponse> response = incidentService.list(environment, page, pageSize, status,
                processDefinitionId, topicId, incidentType, createdAfter, createdBefore, sortBy, sortDir);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get incident detail", description = "UC-26: view root cause, related job and comment history of an incident")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<IncidentDetailResponse>> getById(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        IncidentDetailResponse response = incidentService.getById(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Retry an incident", description = "UC-27: retry a job-linked incident (UpdateJobRetriesCommand) or a non-job incident (ResolveIncidentCommand)")
    @PostMapping("/{id}/retry")
    public ResponseEntity<ApiResponse<Map<String, Object>>> retry(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) RetryIncidentRequest request) {
        Map<String, Object> response = incidentService.retry(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Bulk retry incidents", description = "UC-28: retry many incidents matching a filter, processed synchronously or as a background job")
    @PostMapping("/bulk-retry")
    public ResponseEntity<ApiResponse<Map<String, Object>>> bulkRetry(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody BulkRetryIncidentRequest request) {
        Map<String, Object> response = incidentService.bulkRetry(environment, request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success(response));
    }

    @Operation(summary = "Resolve an incident manually", description = "UC-29: mark an incident as resolved outside the system (platform tracking only, no Zeebe call)")
    @PostMapping("/{id}/resolve")
    public ResponseEntity<ApiResponse<IncidentDetailResponse>> resolve(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody ResolveIncidentRequest request) {
        IncidentDetailResponse response = incidentService.resolve(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}

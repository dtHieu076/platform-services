package com.workflowplatform.core.incident;

import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.incident.dto.BulkRetryIncidentRequest;
import com.workflowplatform.core.incident.dto.IncidentDetailResponse;
import com.workflowplatform.core.incident.dto.IncidentListItemResponse;
import com.workflowplatform.core.incident.dto.ResolveIncidentRequest;
import com.workflowplatform.core.incident.dto.RetryIncidentRequest;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for Incident management.
 * Covers UC-25 -> UC-29 (list, detail, single retry, bulk retry, manual
 * resolve).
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
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize,
            @RequestParam(value = "status", defaultValue = "open") String status,
            @RequestParam(value = "processDefinitionId", required = false) UUID processDefinitionId,
            @RequestParam(value = "topicId", required = false) UUID topicId,
            @RequestParam(value = "incidentType", required = false) String incidentType,
            @RequestParam(value = "createdAfter", required = false) Instant createdAfter,
            @RequestParam(value = "createdBefore", required = false) Instant createdBefore,
            @RequestParam(value = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "desc") String sortDir) {
        PageResponse<IncidentListItemResponse> response = incidentService.list(environment, page, pageSize, status,
                processDefinitionId, topicId, incidentType, createdAfter, createdBefore, sortBy, sortDir);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get incident detail", description = "UC-26: view root cause, related job and comment history of an incident")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<IncidentDetailResponse>> getById(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        IncidentDetailResponse response = incidentService.getById(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Retry an incident", description = "UC-27: retry a job-linked incident (UpdateJobRetriesCommand) or a non-job incident (ResolveIncidentCommand)")
    @PostMapping("/{id}/retry")
    public ResponseEntity<ApiResponse<Map<String, Object>>> retry(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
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
            @PathVariable("id") UUID id,
            @Valid @RequestBody ResolveIncidentRequest request) {
        IncidentDetailResponse response = incidentService.resolve(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Add comment to incident", description = "UC-21: Thêm bình luận/ghi chú nghiệp vụ thủ công vào incident")
    @PostMapping("/{id}/comments")
    public ResponseEntity<ApiResponse<IncidentDetailResponse>> addComment(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @RequestBody Map<String, String> body) {
        String content = body.get("content");
        if (content == null || content.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Nội dung bình luận không được để trống");
        }
        IncidentDetailResponse response = incidentService.addComment(environment, id, content);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Delete comment from incident", description = "UC-21: Xóa bình luận nghiệp vụ thủ công")
    @DeleteMapping("/{id}/comments/{commentId}")
    public ResponseEntity<ApiResponse<Void>> deleteComment(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @PathVariable("commentId") UUID commentId) {
        incidentService.deleteComment(environment, id, commentId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
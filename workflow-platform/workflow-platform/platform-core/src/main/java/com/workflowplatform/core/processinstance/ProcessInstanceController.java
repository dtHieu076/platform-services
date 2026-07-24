package com.workflowplatform.core.processinstance;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.processinstance.dto.MoveTokenRequest;
import com.workflowplatform.core.processinstance.dto.ProcessInstanceDetailResponse;
import com.workflowplatform.core.processinstance.dto.ProcessInstanceHistoryResponse;
import com.workflowplatform.core.processinstance.dto.ProcessInstanceListItemResponse;
import com.workflowplatform.core.processinstance.dto.ProcessInstanceResponse;
import com.workflowplatform.core.processinstance.dto.ProcessInstanceSummaryResponse;
import com.workflowplatform.core.processinstance.dto.StartProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.TerminateProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.UpdateVariableRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import org.springframework.http.HttpHeaders;
import java.util.concurrent.TimeUnit;
import com.workflowplatform.core.processinstance.dto.BpmnTargetElementResponse;
import com.workflowplatform.core.processinstance.dto.BulkTerminatePreviewRequest;
import com.workflowplatform.core.processinstance.dto.BulkTerminatePreviewResponse;
import com.workflowplatform.core.processinstance.dto.BulkTerminateProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.BulkTerminateResponse;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for Process Instance management.
 * Covers UC-13 -> UC-23 (start, list, detail, suspend/resume, terminate,
 * history, variable override and manual token move).
 * Note: caller may be an AdminUI user (Bearer JWT) or a satellite service /
 * external system (X-Api-Key) for the start/get endpoints, per spec section
 * 1.2.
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
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize,
            @RequestParam(value = "status", required = false) List<String> status,
            @RequestParam(value = "processDefinitionId", required = false) UUID processDefinitionId,
            @RequestParam(value = "processKey", required = false) String processKey,
            @RequestParam(value = "businessKey", required = false) String businessKey,
            @RequestParam(value = "startedByServiceId", required = false) UUID startedByServiceId,
            @RequestParam(value = "startedAfter", required = false) Instant startedAfter,
            @RequestParam(value = "startedBefore", required = false) Instant startedBefore,
            @RequestParam(value = "hasIncident", required = false) Boolean hasIncident,
            @RequestParam(value = "sortBy", defaultValue = "startTime") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "desc") String sortDir) {
        PageResponse<ProcessInstanceListItemResponse> response = processInstanceService.list(
                environment, page, pageSize, status, processDefinitionId, processKey, businessKey,
                startedByServiceId, startedAfter, startedBefore, hasIncident, sortBy, sortDir);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get process instance detail", description = "UC-16: view current elements, variables, jobs and incidents of an instance")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProcessInstanceDetailResponse>> getById(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @RequestParam(value = "includeVariables", defaultValue = "true") Boolean includeVariables,
            @RequestParam(value = "includeActiveElements", defaultValue = "true") Boolean includeActiveElements) {
        ProcessInstanceDetailResponse response = processInstanceService.getById(environment, id, includeVariables,
                includeActiveElements);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Suspend a process instance", description = "UC-17: soft-suspend at platform level, Job Gateway stops dispatching jobs for this instance")
    @PostMapping("/{id}/suspend")
    public ResponseEntity<ApiResponse<ProcessInstanceResponse>> suspend(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        ProcessInstanceResponse response = processInstanceService.suspend(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Resume a process instance", description = "UC-18: resume dispatching jobs for a previously suspended instance")
    @PostMapping("/{id}/resume")
    public ResponseEntity<ApiResponse<ProcessInstanceResponse>> resume(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        ProcessInstanceResponse response = processInstanceService.resume(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Terminate a process instance", description = "UC-19: permanently cancel a process instance via Zeebe CancelProcessInstanceCommand")
    @PostMapping("/{id}/terminate")
    public ResponseEntity<ApiResponse<ProcessInstanceResponse>> terminate(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody TerminateProcessInstanceRequest request) {
        ProcessInstanceResponse response = processInstanceService.terminate(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Bulk terminate process instances", description = "US-015 extended: cancel multiple instances matching a filter. "
            + "Runs synchronously when matched<=100, otherwise queues a background job "
            + "(poll GET /background-jobs/{id}). Requires confirm=true + reason.")
    @PostMapping("/bulk-terminate")
    public ResponseEntity<ApiResponse<BulkTerminateResponse>> bulkTerminate(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody BulkTerminateProcessInstanceRequest request) {
        BulkTerminateResponse response = processInstanceService.bulkTerminate(environment, request);
        // 202 Accepted for async so clients know to poll; 200 OK for sync
        HttpStatus status = "async".equals(response.getMode()) ? HttpStatus.ACCEPTED : HttpStatus.OK;
        return ResponseEntity.status(status).body(ApiResponse.success(response));
    }

    @Operation(summary = "Get full execution history", description = "UC-20: full audit trail of elements, variables, incidents and admin actions")
    @GetMapping("/{id}/history")
    public ResponseEntity<ApiResponse<ProcessInstanceHistoryResponse>> getHistory(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        ProcessInstanceHistoryResponse response = processInstanceService.getHistory(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Override a running instance variable", description = "UC-21: high-risk operational override, requires confirm=true and a mandatory reason")
    @PutMapping("/{id}/variables")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateVariable(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateVariableRequest request) {
        Map<String, Object> response = processInstanceService.updateVariable(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Manually move an execution token", description = "UC-22: highest-risk use case, moves the token to another BPMN element, requires confirm=true")
    @PostMapping("/{id}/move-token")
    public ResponseEntity<ApiResponse<Map<String, Object>>> moveToken(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody MoveTokenRequest request) {
        Map<String, Object> response = processInstanceService.moveToken(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Lấy dữ liệu tóm tắt siêu nhẹ của thực thể quy trình", description = "US-020 MR: Polling định kỳ mỗi 10s lấy trạng thái, số lượng sự cố/phần tử để refresh UI chi tiết")
    @GetMapping("/{id}/summary")
    public ResponseEntity<ApiResponse<ProcessInstanceSummaryResponse>> getSummary(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        ProcessInstanceSummaryResponse summary = processInstanceService.getSummary(environment, id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate")
                .body(ApiResponse.success(summary));
    }

    @Operation(summary = "Lấy sơ đồ BPMN XML thô của thực thể", description = "US-019 MR: Stream trực tiếp cấu trúc XML không bọc JSON, hỗ trợ ETag và Browser Cache")
    @GetMapping(value = "/{id}/bpmn", produces = { MediaType.APPLICATION_XML_VALUE, MediaType.TEXT_XML_VALUE,
            MediaType.ALL_VALUE })
    public ResponseEntity<String> getBpmnXml(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {

        String bpmnContent = processInstanceService.getBpmnXml(environment, id);
        String etag = "\"" + Integer.toHexString(bpmnContent.hashCode()) + "\"";

        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(1, TimeUnit.DAYS).cachePublic())
                .eTag(etag)
                .contentType(MediaType.APPLICATION_XML)
                .body(bpmnContent);
    }

    @Operation(summary = "Lấy danh sách các điểm đích dịch chuyển Token hợp lệ", description = "US-018: Trả về danh sách Task/Gateways/Events tĩnh lọc từ sơ đồ phục vụ dropdown dịch chuyển")
    @GetMapping("/{id}/bpmn/target-elements")
    public ResponseEntity<ApiResponse<List<BpmnTargetElementResponse>>> getMovableTargetElements(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        List<BpmnTargetElementResponse> targets = processInstanceService.getMovableTargetElements(environment, id);
        return ResponseEntity.ok(ApiResponse.success(targets));
    }

    @Operation(summary = "Xem trước số lượng bản ghi chịu ảnh hưởng trước khi Bulk Terminate", description = "US-015 MR/S1: Nhận bộ lọc lọc, trả về số đếm an toàn khớp điều kiện")
    @PostMapping("/bulk-terminate/preview")
    public ResponseEntity<ApiResponse<BulkTerminatePreviewResponse>> previewBulkTerminate(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody BulkTerminatePreviewRequest request) {
        BulkTerminatePreviewResponse preview = processInstanceService.previewBulkTerminate(environment, request);
        return ResponseEntity.ok(ApiResponse.success(preview));
    }

    @Operation(summary = "Xuất dữ liệu danh sách quy trình thành luồng CSV", description = "SÓNG 2 (API 8): Nhận query params bộ lọc, stream dữ liệu CSV trực tiếp về Client")
    @GetMapping("/export")
    public ResponseEntity<StreamingResponseBody> exportListCsv(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(value = "status", required = false) List<String> status,
            @RequestParam(value = "processDefinitionId", required = false) UUID processDefinitionId,
            @RequestParam(value = "startedAfter", required = false) Instant startedAfter,
            @RequestParam(value = "startedBefore", required = false) Instant startedBefore) {

        var filter = com.workflowplatform.core.processinstance.dto.BulkTerminateProcessInstanceRequest.Filter.builder()
                .status(status)
                .processDefinitionId(processDefinitionId)
                .startedAfter(startedAfter)
                .startedBefore(startedBefore)
                .build();

        StreamingResponseBody stream = processInstanceService.exportListCsvStream(environment, filter);
        String filename = "process-instances-" + Instant.now().getEpochSecond() + ".csv";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=utf-8"))
                .body(stream);
    }
}

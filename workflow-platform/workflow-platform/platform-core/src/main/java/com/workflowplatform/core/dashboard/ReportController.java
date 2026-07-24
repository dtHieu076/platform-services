package com.workflowplatform.core.dashboard;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.dashboard.dto.ExportReportRequest;
import com.workflowplatform.core.dashboard.dto.ProcessPerformanceResponse;
import com.workflowplatform.core.dashboard.dto.ServicePerformanceResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for performance reports and history export.
 * Covers UC-54 (process performance), UC-55 (service performance) and UC-58
 * (export).
 */
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Report", description = "APIs for performance reports and execution history export")
public class ReportController {

    private final ReportService reportService;

    @Operation(summary = "Process performance report", description = "UC-54: completion time and success/failure rate trends for a process definition")
    @GetMapping("/process-performance")
    public ResponseEntity<ApiResponse<List<ProcessPerformanceResponse>>> processPerformance(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(required = false) UUID processDefinitionId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        List<ProcessPerformanceResponse> response = reportService.getProcessPerformance(environment,
                processDefinitionId, from, to);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Service performance report", description = "UC-55: compare throughput/error-rate/latency across satellite services")
    @GetMapping("/service-performance")
    public ResponseEntity<ApiResponse<List<ServicePerformanceResponse>>> servicePerformance(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to) {
        List<ServicePerformanceResponse> response = reportService.getServicePerformance(environment, from, to);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Export execution history report", description = "UC-58: export instances/incidents/jobs history to CSV/Excel, async for large datasets")
    @PostMapping("/export")
    public ResponseEntity<ApiResponse<Map<String, Object>>> export(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody ExportReportRequest request) {
        Map<String, Object> response = reportService.export(environment, request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success(response));
    }
}

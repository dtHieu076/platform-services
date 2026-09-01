package com.workflowplatform.core.dashboard.interfaces.rest;

import com.workflowplatform.core.dashboard.application.port.in.ExportReportUseCase;
import com.workflowplatform.core.dashboard.application.port.in.GetProcessPerformanceReportUseCase;
import com.workflowplatform.core.dashboard.application.port.in.GetServicePerformanceReportUseCase;
import com.workflowplatform.core.dashboard.application.port.out.CurrentReportActorPort;
import com.workflowplatform.core.dashboard.interfaces.rest.mapper.ReportRestMapper;
import com.workflowplatform.core.dashboard.interfaces.rest.request.ExportReportRequest;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@Tag(name = "Report", description = "APIs for performance reports and execution history export")
public class ReportController {
    private final GetProcessPerformanceReportUseCase processPerformance;
    private final GetServicePerformanceReportUseCase servicePerformance;
    private final ExportReportUseCase export;
    private final CurrentReportActorPort currentActor;
    private final ReportRestMapper mapper;

    public ReportController(GetProcessPerformanceReportUseCase processPerformance,
        GetServicePerformanceReportUseCase servicePerformance, ExportReportUseCase export,
        CurrentReportActorPort currentActor, ReportRestMapper mapper) {
        this.processPerformance = processPerformance;
        this.servicePerformance = servicePerformance;
        this.export = export;
        this.currentActor = currentActor;
        this.mapper = mapper;
    }

    @Operation(summary = "Process performance report", description = "UC-54: completion time and success/failure rate trends for a process definition")
    @GetMapping("/process-performance")
    public ResponseEntity<ApiResponse<List>> processPerformance(
        @RequestHeader("X-Environment") String environment,
        @RequestParam(required = false) UUID processDefinitionId,
        @RequestParam(required = false) Instant from,
        @RequestParam(required = false) Instant to) {
        var response = processPerformance.execute(mapper.toQuery(environment, processDefinitionId, from, to)).stream().map(mapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Service performance report", description = "UC-55: compare throughput/error-rate/latency across satellite services")
    @GetMapping("/service-performance")
    public ResponseEntity<ApiResponse<List>> servicePerformance(
        @RequestHeader("X-Environment") String environment,
        @RequestParam(required = false) Instant from,
        @RequestParam(required = false) Instant to) {
        var response = servicePerformance.execute(mapper.toQuery(environment, from, to)).stream().map(mapper::toResponse).toList();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Export execution history report", description = "UC-58: export instances/incidents/jobs history to CSV/Excel, async for large datasets")
    @PostMapping("/export")
    public ResponseEntity<ApiResponse> export(@RequestHeader("X-Environment") String environment, @Valid @RequestBody ExportReportRequest request) {
        var response = mapper.toResponse(export.execute(mapper.toCommand(environment, request, currentActor.currentActorId())));
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success(response));
    }
}

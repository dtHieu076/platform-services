package com.workflowplatform.core.dashboard;

import com.workflowplatform.core.dashboard.dto.request.ExportReportRequest;
import com.workflowplatform.core.dashboard.dto.request.ReportQueryRequest;
import com.workflowplatform.core.dashboard.dto.response.ExportReportResponse;
import com.workflowplatform.core.dashboard.dto.response.ProcessPerformanceResponse;
import com.workflowplatform.core.dashboard.dto.response.ServicePerformanceResponse;
import com.workflowplatform.core.dashboard.service.ReportService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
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

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/reports")
@Tag(name = "Report", description = "APIs for performance reports and execution history export")
public class ReportController {

  private final ReportService reportService;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  @Operation(
      summary = "Process performance report",
      description =
          "UC-54: completion time and success/failure rate trends for a process definition")
  @GetMapping("/process-performance")
  public ResponseEntity<ApiResponse<List<ProcessPerformanceResponse>>> processPerformance(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(required = false) UUID processDefinitionId,
      @RequestParam(required = false) Instant from,
      @RequestParam(required = false) Instant to) {

    UUID environmentId = environmentResolver.resolve(environment);

    ReportQueryRequest request = new ReportQueryRequest(from, to, processDefinitionId);

    return ResponseEntity.ok(
        ApiResponse.success(reportService.processPerformance(environmentId, request)));
  }

  @Operation(
      summary = "Service performance report",
      description = "UC-55: compare throughput/error-rate/latency across satellite services")
  @GetMapping("/service-performance")
  public ResponseEntity<ApiResponse<List<ServicePerformanceResponse>>> servicePerformance(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(required = false) Instant from,
      @RequestParam(required = false) Instant to) {

    UUID environmentId = environmentResolver.resolve(environment);

    ReportQueryRequest request = new ReportQueryRequest(from, to, null);

    return ResponseEntity.ok(
        ApiResponse.success(reportService.servicePerformance(environmentId, request)));
  }

  @Operation(
      summary = "Export execution history report",
      description =
          "UC-58: export instances/incidents/jobs history to CSV/Excel, async for large datasets")
  @PostMapping("/export")
  public ResponseEntity<ApiResponse<ExportReportResponse>> export(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody ExportReportRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    ExportReportResponse response = reportService.export(environmentId, request, actor.id());

    return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success(response));
  }
}

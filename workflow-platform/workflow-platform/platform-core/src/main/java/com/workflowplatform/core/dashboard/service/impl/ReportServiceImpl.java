package com.workflowplatform.core.dashboard.service.impl;

import com.workflowplatform.core.dashboard.dto.request.ExportReportRequest;
import com.workflowplatform.core.dashboard.dto.request.ReportQueryRequest;
import com.workflowplatform.core.dashboard.dto.response.ExportReportResponse;
import com.workflowplatform.core.dashboard.dto.response.ProcessPerformanceResponse;
import com.workflowplatform.core.dashboard.dto.response.ServicePerformanceResponse;
import com.workflowplatform.core.dashboard.integration.DashboardProcessInstanceMetricsPort;
import com.workflowplatform.core.dashboard.integration.DashboardReportExportPort;
import com.workflowplatform.core.dashboard.integration.DashboardServiceMetricsPort;
import com.workflowplatform.core.dashboard.policy.ReportDateRangePolicy;
import com.workflowplatform.core.dashboard.policy.ReportExportPolicy;
import com.workflowplatform.core.dashboard.service.ReportService;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ReportServiceImpl implements ReportService {

  private final DashboardProcessInstanceMetricsPort processInstances;
  private final DashboardServiceMetricsPort services;
  private final DashboardReportExportPort exporter;
  private final ReportDateRangePolicy dateRangePolicy;
  private final ReportExportPolicy exportPolicy;

  // ============================================================
  // 1. PROCESS PERFORMANCE
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public List<ProcessPerformanceResponse> processPerformance(
      UUID environmentId, ReportQueryRequest request) {

    Objects.requireNonNull(request, "request");
    dateRangePolicy.validate(request.from(), request.to());

    return processInstances.processPerformance(
        environmentId, request.processDefinitionId(), request.from(), request.to());
  }

  // ============================================================
  // 2. SERVICE PERFORMANCE
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public List<ServicePerformanceResponse> servicePerformance(
      UUID environmentId, ReportQueryRequest request) {

    Objects.requireNonNull(request, "request");
    dateRangePolicy.validate(request.from(), request.to());

    return services.servicePerformance(environmentId, request.from(), request.to());
  }

  // ============================================================
  // 3. EXPORT
  // ============================================================

  @Override
  public ExportReportResponse export(
      UUID environmentId, ExportReportRequest request, UUID actorId) {

    Objects.requireNonNull(request, "request");
    Objects.requireNonNull(actorId, "actorId is required");

    String scope = exportPolicy.normalizeScope(request.scope());
    String format = exportPolicy.normalizeFormat(request.format());

    dateRangePolicy.validate(request.from(), request.to());

    return exporter.export(
        environmentId,
        scope,
        format,
        request.from(),
        request.to(),
        request.processDefinitionId(),
        actorId);
  }
}

package com.workflowplatform.core.dashboard.service;

import com.workflowplatform.core.dashboard.dto.request.ExportReportRequest;
import com.workflowplatform.core.dashboard.dto.request.ReportQueryRequest;
import com.workflowplatform.core.dashboard.dto.response.ExportReportResponse;
import com.workflowplatform.core.dashboard.dto.response.ProcessPerformanceResponse;
import com.workflowplatform.core.dashboard.dto.response.ServicePerformanceResponse;
import java.util.List;
import java.util.UUID;

public interface ReportService {

  List<ProcessPerformanceResponse> processPerformance(
      UUID environmentId, ReportQueryRequest request);

  List<ServicePerformanceResponse> servicePerformance(
      UUID environmentId, ReportQueryRequest request);

  ExportReportResponse export(UUID environmentId, ExportReportRequest request, UUID actorId);
}

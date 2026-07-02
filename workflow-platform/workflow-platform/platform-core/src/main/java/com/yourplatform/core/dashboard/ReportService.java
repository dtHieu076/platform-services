package com.yourplatform.core.dashboard;

import com.yourplatform.core.dashboard.dto.ExportReportRequest;
import com.yourplatform.core.dashboard.dto.ProcessPerformanceResponse;
import com.yourplatform.core.dashboard.dto.ServicePerformanceResponse;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service contract for performance reports and history export (UC-54, UC-55, UC-58).
 */
public interface ReportService {

    // UC-54: compute performance metrics for a single process definition over time
    List<ProcessPerformanceResponse> getProcessPerformance(String environment, UUID processDefinitionId,
                                                             OffsetDateTime from, OffsetDateTime to);

    // UC-55: compare performance metrics across multiple satellite services
    List<ServicePerformanceResponse> getServicePerformance(String environment, OffsetDateTime from, OffsetDateTime to);

    // UC-58: export historical data (instances/incidents/jobs) to a downloadable file
    Map<String, Object> export(String environment, ExportReportRequest request);
}

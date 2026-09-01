package com.workflowplatform.core.dashboard.interfaces.rest.mapper;

import com.workflowplatform.core.dashboard.application.command.ExportReportCommand;
import com.workflowplatform.core.dashboard.application.query.GetProcessPerformanceReportQuery;
import com.workflowplatform.core.dashboard.application.query.GetServicePerformanceReportQuery;
import com.workflowplatform.core.dashboard.application.view.ExportReportView;
import com.workflowplatform.core.dashboard.application.view.ProcessPerformanceView;
import com.workflowplatform.core.dashboard.application.view.ReportTrendPointView;
import com.workflowplatform.core.dashboard.application.view.ServicePerformanceView;
import com.workflowplatform.core.dashboard.interfaces.rest.request.ExportReportRequest;
import com.workflowplatform.core.dashboard.interfaces.rest.response.ExportReportResponse;
import com.workflowplatform.core.dashboard.interfaces.rest.response.ProcessPerformanceResponse;
import com.workflowplatform.core.dashboard.interfaces.rest.response.ReportTrendPointResponse;
import com.workflowplatform.core.dashboard.interfaces.rest.response.ServicePerformanceResponse;
import java.time.Instant;
import java.util.UUID;

public final class ReportRestMapper {
    public GetProcessPerformanceReportQuery toQuery(String environment, UUID processDefinitionId, Instant from, Instant to) {
        return new GetProcessPerformanceReportQuery(environment, processDefinitionId, from, to);
    }

    public GetServicePerformanceReportQuery toQuery(String environment, Instant from, Instant to) {
        return new GetServicePerformanceReportQuery(environment, from, to);
    }

    public ExportReportCommand toCommand(String environment, ExportReportRequest request, UUID actorId) {
        return new ExportReportCommand(environment, request.scope(), request.from(), request.to(), request.format(), request.processDefinitionId(), actorId);
    }

    public ProcessPerformanceResponse toResponse(ProcessPerformanceView view) {
        return new ProcessPerformanceResponse(
            view.processDefinitionId(),
            view.processName(),
            view.avgDurationMs(),
            view.medianDurationMs(),
            view.successRate(),
            view.successCount(),
            view.failureCount(),
            view.totalCount(),
            view.trend().stream().map(this::toResponse).toList());
    }

    public ServicePerformanceResponse toResponse(ServicePerformanceView view) {
        return new ServicePerformanceResponse(view.serviceId(), view.serviceName(), view.throughput(), view.errorRate(), view.avgResponseTimeMs());
    }

    public ExportReportResponse toResponse(ExportReportView view) {
        return new ExportReportResponse(view.backgroundJobId(), view.status(), view.downloadUrl(), view.metadata());
    }

    private ReportTrendPointResponse toResponse(ReportTrendPointView view) {
        return new ReportTrendPointResponse(view.bucket(), view.value());
    }
}

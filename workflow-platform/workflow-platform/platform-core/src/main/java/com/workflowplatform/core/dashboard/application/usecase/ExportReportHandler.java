package com.workflowplatform.core.dashboard.application.usecase;

import com.workflowplatform.core.dashboard.application.command.ExportReportCommand;
import com.workflowplatform.core.dashboard.application.port.in.ExportReportUseCase;
import com.workflowplatform.core.dashboard.application.port.out.CurrentReportActorPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardEnvironmentPort;
import com.workflowplatform.core.dashboard.application.port.out.DashboardReportExportPort;
import com.workflowplatform.core.dashboard.application.view.ExportReportView;
import com.workflowplatform.core.dashboard.domain.model.ReportExportRequest;
import com.workflowplatform.core.dashboard.domain.policy.ReportDateRangePolicy;
import com.workflowplatform.core.dashboard.domain.policy.ReportExportPolicy;
import com.workflowplatform.core.dashboard.domain.valueobject.ExportFormat;
import com.workflowplatform.core.dashboard.domain.valueobject.ExportScope;
import com.workflowplatform.core.dashboard.domain.valueobject.ReportDateRange;

public final class ExportReportHandler implements ExportReportUseCase {
    private final DashboardEnvironmentPort environments;
    private final CurrentReportActorPort currentActor;
    private final DashboardReportExportPort exporter;
    private final ReportDateRangePolicy dateRangePolicy;
    private final ReportExportPolicy exportPolicy;

    public ExportReportHandler(DashboardEnvironmentPort environments, CurrentReportActorPort currentActor, DashboardReportExportPort exporter,
        ReportDateRangePolicy dateRangePolicy, ReportExportPolicy exportPolicy) {
        this.environments = environments;
        this.currentActor = currentActor;
        this.exporter = exporter;
        this.dateRangePolicy = dateRangePolicy;
        this.exportPolicy = exportPolicy;
    }

    @Override
    public ExportReportView execute(ExportReportCommand command) {
        var range = ReportDateRange.of(command.from(), command.to());
        dateRangePolicy.validate(range);
        var request = new ReportExportRequest(ExportScope.of(command.scope()), range, ExportFormat.of(command.format()), command.processDefinitionId(), command.actorId() == null ? currentActor.currentActorId() : command.actorId());
        exportPolicy.validate(request);
        var environmentId = environments.resolve(command.environment());
        return exporter.export(environmentId, request);
    }
}

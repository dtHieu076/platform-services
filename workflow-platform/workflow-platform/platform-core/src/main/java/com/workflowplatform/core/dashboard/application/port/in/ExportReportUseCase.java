package com.workflowplatform.core.dashboard.application.port.in;

import com.workflowplatform.core.dashboard.application.command.ExportReportCommand;
import com.workflowplatform.core.dashboard.application.view.ExportReportView;

public interface ExportReportUseCase {
    ExportReportView execute(ExportReportCommand command);
}

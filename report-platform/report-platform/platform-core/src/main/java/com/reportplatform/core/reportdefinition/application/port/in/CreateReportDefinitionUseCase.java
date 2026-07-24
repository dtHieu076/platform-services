package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.CreateReportDefinitionCommand;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;

public interface CreateReportDefinitionUseCase {
    ReportDefinitionView execute(CreateReportDefinitionCommand command);
}

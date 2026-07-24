package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.RenameReportDefinitionCommand;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;

public interface RenameReportDefinitionUseCase {
    ReportDefinitionView execute(RenameReportDefinitionCommand command);
}

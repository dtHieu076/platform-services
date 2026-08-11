package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.ChangeDefinitionStatusCommand;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;

public interface ChangeDefinitionStatusUseCase {
    ReportDefinitionView execute(ChangeDefinitionStatusCommand command);
}

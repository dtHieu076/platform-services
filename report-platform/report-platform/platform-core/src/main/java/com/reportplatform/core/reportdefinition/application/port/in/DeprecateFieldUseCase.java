package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.DeprecateFieldCommand;
import com.reportplatform.core.reportdefinition.application.view.VersionView;

public interface DeprecateFieldUseCase {
    VersionView execute(DeprecateFieldCommand command);
}

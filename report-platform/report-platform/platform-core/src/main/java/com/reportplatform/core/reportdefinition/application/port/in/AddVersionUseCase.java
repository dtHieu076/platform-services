package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.AddVersionCommand;
import com.reportplatform.core.reportdefinition.application.view.VersionView;

public interface AddVersionUseCase {
    VersionView execute(AddVersionCommand command);
}

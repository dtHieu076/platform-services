package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.UpdateDraftVersionCommand;
import com.reportplatform.core.reportdefinition.application.view.VersionView;

public interface UpdateDraftVersionUseCase {
    VersionView execute(UpdateDraftVersionCommand command);
}

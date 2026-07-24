package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.ArchiveVersionCommand;
import com.reportplatform.core.reportdefinition.application.view.VersionView;

public interface ArchiveVersionUseCase {
    VersionView execute(ArchiveVersionCommand command);
}

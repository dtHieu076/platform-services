package com.reportplatform.core.reportdefinition.application.port.in;

import com.reportplatform.core.reportdefinition.application.command.PublishVersionCommand;
import com.reportplatform.core.reportdefinition.application.view.VersionView;

public interface PublishVersionUseCase {
    VersionView execute(PublishVersionCommand command);
}

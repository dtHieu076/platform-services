package com.reportplatform.core.platformconfig.application.port.in;

import com.reportplatform.core.platformconfig.application.command.CreateConfigCommand;
import com.reportplatform.core.platformconfig.application.view.ConfigView;

public interface CreateConfigUseCase {
    ConfigView execute(CreateConfigCommand command);
}

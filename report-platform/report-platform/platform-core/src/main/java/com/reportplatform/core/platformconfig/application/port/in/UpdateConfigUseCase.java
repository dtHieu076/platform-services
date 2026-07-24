package com.reportplatform.core.platformconfig.application.port.in;

import com.reportplatform.core.platformconfig.application.command.UpdateConfigCommand;
import com.reportplatform.core.platformconfig.application.view.ConfigView;

public interface UpdateConfigUseCase {
    ConfigView execute(UpdateConfigCommand command);
}

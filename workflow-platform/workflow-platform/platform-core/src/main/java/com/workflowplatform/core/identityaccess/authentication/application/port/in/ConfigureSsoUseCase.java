package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.command.ConfigureSsoCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConfigurationView;

public interface ConfigureSsoUseCase {
    SsoConfigurationView execute(ConfigureSsoCommand command);
}

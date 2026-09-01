package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.command.DisableSsoCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConfigurationView;

public interface DisableSsoUseCase {
    SsoConfigurationView execute(DisableSsoCommand command);
}

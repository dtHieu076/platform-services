package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.command.GetSsoConfigurationCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConfigurationView;

public interface GetSsoConfigurationUseCase {
    SsoConfigurationView execute(GetSsoConfigurationCommand command);
}

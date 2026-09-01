package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.command.LocalLoginCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationView;

public interface LocalLoginUseCase {
    AuthenticationView execute(LocalLoginCommand command);
}

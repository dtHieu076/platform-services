package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.command.LocalLoginCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationSessionView;

public interface LocalLoginUseCase {
    AuthenticationSessionView execute(LocalLoginCommand command);
}

package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.command.LogoutCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.LogoutView;

public interface LogoutUseCase {
    LogoutView execute(LogoutCommand command);
}

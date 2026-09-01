package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.view.LogoutView;
import com.workflowplatform.core.identityaccess.user.application.command.LogoutUserSessionCommand;

public interface LogoutUserSessionUseCase {
    LogoutView execute(LogoutUserSessionCommand command);
}

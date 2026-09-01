package com.workflowplatform.core.identityaccess.user.application.port.in;

import com.workflowplatform.core.identityaccess.user.application.command.DisableUserCommand;

public interface DisableUserUseCase {
    Void execute(DisableUserCommand command);
}
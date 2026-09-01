package com.workflowplatform.core.identityaccess.authentication.application.port.in;

import com.workflowplatform.core.identityaccess.authentication.application.command.CleanupExpiredAuthenticationStateCommand;

public interface CleanupExpiredAuthenticationStateUseCase {
    Void execute(CleanupExpiredAuthenticationStateCommand command);
}

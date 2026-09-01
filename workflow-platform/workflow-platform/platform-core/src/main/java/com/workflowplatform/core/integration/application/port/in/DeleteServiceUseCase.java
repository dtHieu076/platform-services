package com.workflowplatform.core.integration.application.port.in;

import com.workflowplatform.core.integration.application.command.DeleteServiceCommand;

public interface DeleteServiceUseCase {
    Void execute(DeleteServiceCommand command);
}

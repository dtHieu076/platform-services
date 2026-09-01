package com.workflowplatform.core.systemconfig.application.port.in;

import com.workflowplatform.core.systemconfig.application.command.UpdateSystemConfigCommand;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigUpdateResult;

public interface UpdateSystemConfigUseCase {
    SystemConfigUpdateResult execute(UpdateSystemConfigCommand command);
}

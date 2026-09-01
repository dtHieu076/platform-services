package com.workflowplatform.core.systemconfig.application.port.in;

import com.workflowplatform.core.systemconfig.application.command.RestoreSystemConfigCommand;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigRestoreResult;

public interface RestoreSystemConfigUseCase {
    SystemConfigRestoreResult execute(RestoreSystemConfigCommand command);
}

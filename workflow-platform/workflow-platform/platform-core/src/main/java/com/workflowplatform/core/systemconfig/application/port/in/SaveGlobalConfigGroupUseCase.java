package com.workflowplatform.core.systemconfig.application.port.in;

import com.workflowplatform.core.systemconfig.application.command.SaveGlobalConfigGroupCommand;

public interface SaveGlobalConfigGroupUseCase {
    void execute(SaveGlobalConfigGroupCommand command);
}

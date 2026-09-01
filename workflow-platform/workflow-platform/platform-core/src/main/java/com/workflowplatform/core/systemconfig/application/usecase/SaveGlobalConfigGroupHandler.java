package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.systemconfig.application.command.SaveGlobalConfigGroupCommand;
import com.workflowplatform.core.systemconfig.application.port.in.GlobalSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.SaveGlobalConfigGroupUseCase;

public final class SaveGlobalConfigGroupHandler implements SaveGlobalConfigGroupUseCase {
    private final GlobalSystemConfigUseCase delegate;

    public SaveGlobalConfigGroupHandler(GlobalSystemConfigUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    public void execute(SaveGlobalConfigGroupCommand command) {
        delegate.saveGroup(command);
    }
}

package com.workflowplatform.core.systemconfig.infrastructure.transaction;

import com.workflowplatform.core.systemconfig.application.command.SaveGlobalConfigGroupCommand;
import com.workflowplatform.core.systemconfig.application.port.in.SaveGlobalConfigGroupUseCase;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalSaveGlobalConfigGroupUseCase implements SaveGlobalConfigGroupUseCase {
    private final SaveGlobalConfigGroupUseCase delegate;

    public TransactionalSaveGlobalConfigGroupUseCase(SaveGlobalConfigGroupUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public void execute(SaveGlobalConfigGroupCommand command) {
        delegate.execute(command);
    }
}

package com.workflowplatform.core.systemconfig.infrastructure.transaction;

import com.workflowplatform.core.systemconfig.application.command.UpdateSystemConfigCommand;
import com.workflowplatform.core.systemconfig.application.port.in.UpdateSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigUpdateResult;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalUpdateSystemConfigUseCase implements UpdateSystemConfigUseCase {
    private final UpdateSystemConfigUseCase delegate;

    public TransactionalUpdateSystemConfigUseCase(UpdateSystemConfigUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public SystemConfigUpdateResult execute(UpdateSystemConfigCommand command) {
        return delegate.execute(command);
    }
}

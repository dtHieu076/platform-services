package com.workflowplatform.core.systemconfig.infrastructure.transaction;

import com.workflowplatform.core.systemconfig.application.command.RestoreSystemConfigCommand;
import com.workflowplatform.core.systemconfig.application.port.in.RestoreSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigRestoreResult;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalRestoreSystemConfigUseCase implements RestoreSystemConfigUseCase {
    private final RestoreSystemConfigUseCase delegate;

    public TransactionalRestoreSystemConfigUseCase(RestoreSystemConfigUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public SystemConfigRestoreResult execute(RestoreSystemConfigCommand command) {
        return delegate.execute(command);
    }
}

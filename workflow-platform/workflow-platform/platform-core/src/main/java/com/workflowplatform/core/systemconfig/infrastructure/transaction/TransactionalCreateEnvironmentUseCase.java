package com.workflowplatform.core.systemconfig.infrastructure.transaction;

import com.workflowplatform.core.systemconfig.application.command.CreateEnvironmentCommand;
import com.workflowplatform.core.systemconfig.application.port.in.CreateEnvironmentUseCase;
import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalCreateEnvironmentUseCase implements CreateEnvironmentUseCase {
    private final CreateEnvironmentUseCase delegate;

    public TransactionalCreateEnvironmentUseCase(CreateEnvironmentUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public EnvironmentView execute(CreateEnvironmentCommand command) {
        return delegate.execute(command);
    }
}

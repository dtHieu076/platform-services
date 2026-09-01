package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.systemconfig.application.command.CreateEnvironmentCommand;
import com.workflowplatform.core.systemconfig.application.port.in.CreateEnvironmentUseCase;
import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;

public final class CreateEnvironmentHandler implements CreateEnvironmentUseCase {
    private final CreateEnvironmentUseCase delegate;

    public CreateEnvironmentHandler(CreateEnvironmentUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    public EnvironmentView execute(CreateEnvironmentCommand command) {
        return delegate.execute(command);
    }
}

package com.workflowplatform.core.identityaccess.bootstrap.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.bootstrap.application.command.BootstrapAdministratorCommand;
import com.workflowplatform.core.identityaccess.bootstrap.application.port.in.BootstrapAdministratorUseCase;
import com.workflowplatform.core.identityaccess.bootstrap.application.view.BootstrapAdministratorView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalBootstrapAdministratorUseCase
        implements BootstrapAdministratorUseCase {

    private final BootstrapAdministratorUseCase delegate;

    public TransactionalBootstrapAdministratorUseCase(
            BootstrapAdministratorUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public BootstrapAdministratorView bootstrap(
            BootstrapAdministratorCommand command) {
        return delegate.bootstrap(command);
    }
}

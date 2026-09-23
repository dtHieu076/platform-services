package com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.authentication.application.port.in.DisableSsoUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.command.DisableSsoCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConfigurationView;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalDisableSsoUseCase implements DisableSsoUseCase {
    private final DisableSsoUseCase delegate;

    public TransactionalDisableSsoUseCase(DisableSsoUseCase delegate) {
        this.delegate = delegate;
    }

    @Transactional
    public SsoConfigurationView execute(DisableSsoCommand command) {
        return delegate.execute(command);
    }
}

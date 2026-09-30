package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.command.RegisterServiceCommand;
import com.workflowplatform.core.integration.application.port.in.RegisterServiceUseCase;
import com.workflowplatform.core.integration.application.view.ServiceView;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalRegisterServiceUseCase implements RegisterServiceUseCase {

    private final RegisterServiceUseCase delegate;

    public TransactionalRegisterServiceUseCase(RegisterServiceUseCase delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    @Override
    @Transactional
    public ServiceView execute(RegisterServiceCommand command) {
        return delegate.execute(command);
    }
}
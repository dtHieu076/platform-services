package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.RegisterServiceUseCase;
import com.workflowplatform.core.integration.application.command.RegisterServiceCommand;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalRegisterServiceUseCase implements RegisterServiceUseCase {
    private final RegisterServiceUseCase delegate;
    public TransactionalRegisterServiceUseCase(RegisterServiceUseCase delegate) { this.delegate = delegate; }
    @Override
    @Transactional
    public ServiceDetailView execute(RegisterServiceCommand input) { return delegate.execute(input); }
}

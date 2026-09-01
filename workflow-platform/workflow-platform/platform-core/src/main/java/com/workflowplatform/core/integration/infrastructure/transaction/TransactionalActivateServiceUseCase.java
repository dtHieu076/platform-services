package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.ActivateServiceUseCase;
import com.workflowplatform.core.integration.application.command.ActivateServiceCommand;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalActivateServiceUseCase implements ActivateServiceUseCase {
    private final ActivateServiceUseCase delegate;
    public TransactionalActivateServiceUseCase(ActivateServiceUseCase delegate) { this.delegate = delegate; }
    @Override
    @Transactional
    public ServiceDetailView execute(ActivateServiceCommand input) { return delegate.execute(input); }
}

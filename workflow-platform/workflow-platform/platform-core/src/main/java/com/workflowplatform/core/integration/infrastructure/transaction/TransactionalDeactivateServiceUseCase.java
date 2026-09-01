package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.DeactivateServiceUseCase;
import com.workflowplatform.core.integration.application.command.DeactivateServiceCommand;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalDeactivateServiceUseCase implements DeactivateServiceUseCase {
    private final DeactivateServiceUseCase delegate;
    public TransactionalDeactivateServiceUseCase(DeactivateServiceUseCase delegate) { this.delegate = delegate; }
    @Override
    @Transactional
    public ServiceDetailView execute(DeactivateServiceCommand input) { return delegate.execute(input); }
}

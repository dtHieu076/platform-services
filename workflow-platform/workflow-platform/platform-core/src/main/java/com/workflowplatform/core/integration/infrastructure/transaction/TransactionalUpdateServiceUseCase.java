package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.UpdateServiceUseCase;
import com.workflowplatform.core.integration.application.command.UpdateServiceCommand;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalUpdateServiceUseCase implements UpdateServiceUseCase {
    private final UpdateServiceUseCase delegate;
    public TransactionalUpdateServiceUseCase(UpdateServiceUseCase delegate) { this.delegate = delegate; }
    @Override
    @Transactional
    public ServiceDetailView execute(UpdateServiceCommand input) { return delegate.execute(input); }
}

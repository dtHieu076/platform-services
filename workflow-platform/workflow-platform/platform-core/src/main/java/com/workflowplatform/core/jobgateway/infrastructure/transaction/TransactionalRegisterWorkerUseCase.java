package com.workflowplatform.core.jobgateway.infrastructure.transaction;

import com.workflowplatform.core.jobgateway.application.command.RegisterWorkerCommand;
import com.workflowplatform.core.jobgateway.application.port.in.RegisterWorkerUseCase;
import com.workflowplatform.core.jobgateway.application.view.RegisterWorkerView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalRegisterWorkerUseCase implements RegisterWorkerUseCase {
    private final RegisterWorkerUseCase delegate;
    public TransactionalRegisterWorkerUseCase(RegisterWorkerUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public RegisterWorkerView execute(RegisterWorkerCommand command) { return delegate.execute(command); }
}

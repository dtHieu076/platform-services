package com.workflowplatform.core.jobgateway.infrastructure.transaction;

import com.workflowplatform.core.jobgateway.application.command.CompleteJobCommand;
import com.workflowplatform.core.jobgateway.application.port.in.CompleteJobUseCase;
import com.workflowplatform.core.jobgateway.application.view.CompleteJobView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalCompleteJobUseCase implements CompleteJobUseCase {
    private final CompleteJobUseCase delegate;
    public TransactionalCompleteJobUseCase(CompleteJobUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public CompleteJobView execute(CompleteJobCommand command) { return delegate.execute(command); }
}

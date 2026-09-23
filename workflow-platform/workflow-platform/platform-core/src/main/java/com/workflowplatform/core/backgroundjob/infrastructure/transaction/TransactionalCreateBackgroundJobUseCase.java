package com.workflowplatform.core.backgroundjob.infrastructure.transaction;

import com.workflowplatform.core.backgroundjob.application.command.CreateBackgroundJobCommand;
import com.workflowplatform.core.backgroundjob.application.port.in.CreateBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobReceipt;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalCreateBackgroundJobUseCase implements CreateBackgroundJobUseCase {
    private final CreateBackgroundJobUseCase delegate;

    public TransactionalCreateBackgroundJobUseCase(CreateBackgroundJobUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public BackgroundJobReceipt create(CreateBackgroundJobCommand command) {
        return delegate.create(command);
    }
}

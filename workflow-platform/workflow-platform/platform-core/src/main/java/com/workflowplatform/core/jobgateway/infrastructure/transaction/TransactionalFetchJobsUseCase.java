package com.workflowplatform.core.jobgateway.infrastructure.transaction;

import com.workflowplatform.core.jobgateway.application.command.FetchJobsCommand;
import com.workflowplatform.core.jobgateway.application.port.in.FetchJobsUseCase;
import com.workflowplatform.core.jobgateway.application.view.FetchJobsView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalFetchJobsUseCase implements FetchJobsUseCase {
    private final FetchJobsUseCase delegate;
    public TransactionalFetchJobsUseCase(FetchJobsUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public FetchJobsView execute(FetchJobsCommand command) { return delegate.execute(command); }
}

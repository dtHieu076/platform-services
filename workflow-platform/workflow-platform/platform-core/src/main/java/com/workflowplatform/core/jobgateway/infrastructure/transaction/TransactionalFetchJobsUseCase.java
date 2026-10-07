package com.workflowplatform.core.jobgateway.infrastructure.transaction;

import com.workflowplatform.core.jobgateway.application.command.FetchJobsCommand;
import com.workflowplatform.core.jobgateway.application.port.in.FetchJobsUseCase;
import com.workflowplatform.core.jobgateway.application.view.FetchJobsView;

public class TransactionalFetchJobsUseCase implements FetchJobsUseCase {

  private final FetchJobsUseCase delegate;

  public TransactionalFetchJobsUseCase(FetchJobsUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  public FetchJobsView execute(FetchJobsCommand command) {
    return delegate.execute(command);
  }
}

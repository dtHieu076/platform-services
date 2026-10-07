package com.workflowplatform.core.jobgateway.infrastructure.transaction;

import com.workflowplatform.core.jobgateway.application.command.FailJobCommand;
import com.workflowplatform.core.jobgateway.application.port.in.FailJobUseCase;
import com.workflowplatform.core.jobgateway.application.view.FailJobView;

public class TransactionalFailJobUseCase implements FailJobUseCase {

  private final FailJobUseCase delegate;

  public TransactionalFailJobUseCase(FailJobUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  public FailJobView execute(FailJobCommand command) {
    return delegate.execute(command);
  }
}

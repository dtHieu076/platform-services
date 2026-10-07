package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.command.DeleteServiceCommand;
import com.workflowplatform.core.integration.application.port.in.DeleteServiceUseCase;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalDeleteServiceUseCase implements DeleteServiceUseCase {
  private final DeleteServiceUseCase delegate;

  public TransactionalDeleteServiceUseCase(DeleteServiceUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional
  public Void execute(DeleteServiceCommand input) {
    return delegate.execute(input);
  }
}

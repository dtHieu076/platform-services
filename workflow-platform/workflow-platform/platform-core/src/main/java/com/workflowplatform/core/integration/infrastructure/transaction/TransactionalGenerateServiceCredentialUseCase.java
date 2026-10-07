package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.command.GenerateServiceCredentialCommand;
import com.workflowplatform.core.integration.application.port.in.GenerateServiceCredentialUseCase;
import com.workflowplatform.core.integration.application.view.CredentialCreatedView;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalGenerateServiceCredentialUseCase
    implements GenerateServiceCredentialUseCase {
  private final GenerateServiceCredentialUseCase delegate;

  public TransactionalGenerateServiceCredentialUseCase(GenerateServiceCredentialUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional
  public CredentialCreatedView execute(GenerateServiceCredentialCommand input) {
    return delegate.execute(input);
  }
}

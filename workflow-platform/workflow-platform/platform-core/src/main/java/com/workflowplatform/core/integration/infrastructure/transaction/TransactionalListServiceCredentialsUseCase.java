package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.ListServiceCredentialsUseCase;
import com.workflowplatform.core.integration.application.query.ListServiceCredentialsQuery;
import com.workflowplatform.core.integration.application.view.ServiceCredentialView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalListServiceCredentialsUseCase implements ListServiceCredentialsUseCase {
  private final ListServiceCredentialsUseCase delegate;

  public TransactionalListServiceCredentialsUseCase(ListServiceCredentialsUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional(readOnly = true)
  public List<ServiceCredentialView> execute(ListServiceCredentialsQuery query) {
    return delegate.execute(query);
  }
}

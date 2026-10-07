package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.ListServicesUseCase;
import com.workflowplatform.core.integration.application.query.ListServicesQuery;
import com.workflowplatform.core.integration.application.view.ServicePageView;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalListServicesUseCase implements ListServicesUseCase {
  private final ListServicesUseCase delegate;

  public TransactionalListServicesUseCase(ListServicesUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional(readOnly = true)
  public ServicePageView execute(ListServicesQuery query) {
    return delegate.execute(query);
  }
}

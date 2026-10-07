package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.GetServiceByIdUseCase;
import com.workflowplatform.core.integration.application.query.GetServiceByIdQuery;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalGetServiceByIdUseCase implements GetServiceByIdUseCase {
  private final GetServiceByIdUseCase delegate;

  public TransactionalGetServiceByIdUseCase(GetServiceByIdUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional(readOnly = true)
  public ServiceDetailView execute(GetServiceByIdQuery query) {
    return delegate.execute(query);
  }
}

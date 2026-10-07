package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.LookupServicesUseCase;
import com.workflowplatform.core.integration.application.query.LookupServicesQuery;
import com.workflowplatform.core.integration.application.view.ServiceLookupView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalLookupServicesUseCase implements LookupServicesUseCase {
  private final LookupServicesUseCase delegate;

  public TransactionalLookupServicesUseCase(LookupServicesUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional(readOnly = true)
  public List<ServiceLookupView> execute(LookupServicesQuery query) {
    return delegate.execute(query);
  }
}

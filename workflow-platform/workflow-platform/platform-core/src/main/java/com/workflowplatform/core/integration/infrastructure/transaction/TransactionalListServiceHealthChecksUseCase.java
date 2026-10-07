package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.ListServiceHealthChecksUseCase;
import com.workflowplatform.core.integration.application.query.ListServiceHealthChecksQuery;
import com.workflowplatform.core.integration.application.view.ServiceHealthCheckView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalListServiceHealthChecksUseCase implements ListServiceHealthChecksUseCase {
  private final ListServiceHealthChecksUseCase delegate;

  public TransactionalListServiceHealthChecksUseCase(ListServiceHealthChecksUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional(readOnly = true)
  public List<ServiceHealthCheckView> execute(ListServiceHealthChecksQuery query) {
    return delegate.execute(query);
  }
}

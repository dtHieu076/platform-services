package com.workflowplatform.core.processinstance.infrastructure.transaction;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceDetailUseCase;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceDetailQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceDetailView;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalGetProcessInstanceDetailUseCase
    implements GetProcessInstanceDetailUseCase {

  private final GetProcessInstanceDetailUseCase delegate;

  public TransactionalGetProcessInstanceDetailUseCase(GetProcessInstanceDetailUseCase delegate) {
    this.delegate = Objects.requireNonNull(delegate, "delegate");
  }

  @Override
  @Transactional(readOnly = true)
  public ProcessInstanceDetailView execute(GetProcessInstanceDetailQuery query) {
    return delegate.execute(Objects.requireNonNull(query, "query"));
  }
}

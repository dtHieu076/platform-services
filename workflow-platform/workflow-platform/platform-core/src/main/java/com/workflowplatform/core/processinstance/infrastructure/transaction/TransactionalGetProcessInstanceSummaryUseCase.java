package com.workflowplatform.core.processinstance.infrastructure.transaction;

import com.workflowplatform.core.processinstance.application.port.in.GetProcessInstanceSummaryUseCase;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceSummaryQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceSummaryView;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalGetProcessInstanceSummaryUseCase
    implements GetProcessInstanceSummaryUseCase {

  private final GetProcessInstanceSummaryUseCase delegate;

  public TransactionalGetProcessInstanceSummaryUseCase(GetProcessInstanceSummaryUseCase delegate) {
    this.delegate = Objects.requireNonNull(delegate, "delegate");
  }

  @Override
  @Transactional(readOnly = true)
  public ProcessInstanceSummaryView execute(GetProcessInstanceSummaryQuery query) {
    return delegate.execute(Objects.requireNonNull(query, "query"));
  }
}

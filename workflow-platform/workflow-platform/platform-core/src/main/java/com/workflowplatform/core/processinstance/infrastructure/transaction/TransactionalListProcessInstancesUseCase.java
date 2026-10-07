package com.workflowplatform.core.processinstance.infrastructure.transaction;

import com.workflowplatform.core.processinstance.application.port.in.ListProcessInstancesUseCase;
import com.workflowplatform.core.processinstance.application.query.ListProcessInstancesQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstancePageView;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transactional decorator cho use case list process instances.
 *
 * <p>Đảm bảo toàn bộ luồng đọc (specification + batch lookup + N+1 incident count) chạy trong một
 * read-only transaction, giữ tính nhất quán giữa page metadata và items.
 */
public class TransactionalListProcessInstancesUseCase implements ListProcessInstancesUseCase {

  private final ListProcessInstancesUseCase delegate;

  public TransactionalListProcessInstancesUseCase(ListProcessInstancesUseCase delegate) {
    this.delegate = Objects.requireNonNull(delegate, "delegate");
  }

  @Override
  @Transactional(readOnly = true)
  public ProcessInstancePageView execute(ListProcessInstancesQuery query) {
    return delegate.execute(Objects.requireNonNull(query, "query"));
  }
}

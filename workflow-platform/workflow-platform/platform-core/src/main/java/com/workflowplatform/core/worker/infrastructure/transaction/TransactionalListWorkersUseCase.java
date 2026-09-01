package com.workflowplatform.core.worker.infrastructure.transaction;

import com.workflowplatform.core.worker.application.port.in.ListWorkersUseCase;
import com.workflowplatform.core.worker.application.query.ListWorkersQuery;
import com.workflowplatform.core.worker.application.view.WorkerView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalListWorkersUseCase implements ListWorkersUseCase {
    private final ListWorkersUseCase delegate;
    public TransactionalListWorkersUseCase(ListWorkersUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional(readOnly = true) public List<WorkerView> execute(ListWorkersQuery query) { return delegate.execute(query); }
}

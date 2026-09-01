package com.workflowplatform.core.usertask.infrastructure.transaction;

import com.workflowplatform.core.usertask.application.port.in.LookupUserTasksUseCase;
import com.workflowplatform.core.usertask.application.query.LookupUserTasksQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskLookupView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalLookupUserTasksUseCase implements LookupUserTasksUseCase {
    private final LookupUserTasksUseCase delegate;
    public TransactionalLookupUserTasksUseCase(LookupUserTasksUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional(readOnly = true) public List<UserTaskLookupView> execute(LookupUserTasksQuery query) { return delegate.execute(query); }
}

package com.workflowplatform.core.usertask.infrastructure.transaction;

import com.workflowplatform.core.usertask.application.port.in.ListUserTasksUseCase;
import com.workflowplatform.core.usertask.application.query.ListUserTasksQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskPageView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalListUserTasksUseCase implements ListUserTasksUseCase {
    private final ListUserTasksUseCase delegate;
    public TransactionalListUserTasksUseCase(ListUserTasksUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional(readOnly = true) public UserTaskPageView execute(ListUserTasksQuery query) { return delegate.execute(query); }
}

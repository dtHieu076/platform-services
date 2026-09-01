package com.workflowplatform.core.usertask.infrastructure.transaction;

import com.workflowplatform.core.usertask.application.port.in.GetUserTaskByIdUseCase;
import com.workflowplatform.core.usertask.application.query.GetUserTaskByIdQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalGetUserTaskByIdUseCase implements GetUserTaskByIdUseCase {
    private final GetUserTaskByIdUseCase delegate;
    public TransactionalGetUserTaskByIdUseCase(GetUserTaskByIdUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional(readOnly = true) public UserTaskDetailView execute(GetUserTaskByIdQuery query) { return delegate.execute(query); }
}

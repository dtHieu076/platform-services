package com.workflowplatform.core.usertask.infrastructure.transaction;

import com.workflowplatform.core.usertask.application.command.AssignUserTaskCommand;
import com.workflowplatform.core.usertask.application.port.in.AssignUserTaskUseCase;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalAssignUserTaskUseCase implements AssignUserTaskUseCase {
    private final AssignUserTaskUseCase delegate;
    public TransactionalAssignUserTaskUseCase(AssignUserTaskUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional public UserTaskDetailView execute(AssignUserTaskCommand command) { return delegate.execute(command); }
}

package com.workflowplatform.core.usertask.infrastructure.transaction;

import com.workflowplatform.core.usertask.application.command.CompleteUserTaskCommand;
import com.workflowplatform.core.usertask.application.port.in.CompleteUserTaskUseCase;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalCompleteUserTaskUseCase implements CompleteUserTaskUseCase {
    private final CompleteUserTaskUseCase delegate;
    public TransactionalCompleteUserTaskUseCase(CompleteUserTaskUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional public UserTaskDetailView execute(CompleteUserTaskCommand command) { return delegate.execute(command); }
}

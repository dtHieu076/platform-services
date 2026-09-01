package com.workflowplatform.core.usertask.infrastructure.transaction;

import com.workflowplatform.core.usertask.application.command.UnclaimUserTaskCommand;
import com.workflowplatform.core.usertask.application.port.in.UnclaimUserTaskUseCase;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalUnclaimUserTaskUseCase implements UnclaimUserTaskUseCase {
    private final UnclaimUserTaskUseCase delegate;
    public TransactionalUnclaimUserTaskUseCase(UnclaimUserTaskUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional public UserTaskDetailView execute(UnclaimUserTaskCommand command) { return delegate.execute(command); }
}

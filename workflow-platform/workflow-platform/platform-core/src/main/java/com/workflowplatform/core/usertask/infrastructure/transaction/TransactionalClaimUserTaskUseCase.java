package com.workflowplatform.core.usertask.infrastructure.transaction;

import com.workflowplatform.core.usertask.application.command.ClaimUserTaskCommand;
import com.workflowplatform.core.usertask.application.port.in.ClaimUserTaskUseCase;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalClaimUserTaskUseCase implements ClaimUserTaskUseCase {
    private final ClaimUserTaskUseCase delegate;
    public TransactionalClaimUserTaskUseCase(ClaimUserTaskUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional public UserTaskDetailView execute(ClaimUserTaskCommand command) { return delegate.execute(command); }
}

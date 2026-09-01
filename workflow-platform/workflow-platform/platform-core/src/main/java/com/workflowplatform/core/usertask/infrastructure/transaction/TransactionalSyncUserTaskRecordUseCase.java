package com.workflowplatform.core.usertask.infrastructure.transaction;

import com.workflowplatform.core.usertask.application.command.SyncUserTaskRecordCommand;
import com.workflowplatform.core.usertask.application.port.in.SyncUserTaskRecordUseCase;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalSyncUserTaskRecordUseCase implements SyncUserTaskRecordUseCase {
    private final SyncUserTaskRecordUseCase delegate;
    public TransactionalSyncUserTaskRecordUseCase(SyncUserTaskRecordUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional public UserTaskDetailView execute(SyncUserTaskRecordCommand command) { return delegate.execute(command); }
}

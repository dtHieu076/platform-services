package com.workflowplatform.core.usertask.application.port.in;

import com.workflowplatform.core.usertask.application.command.SyncUserTaskRecordCommand;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;

public interface SyncUserTaskRecordUseCase {
    UserTaskDetailView execute(SyncUserTaskRecordCommand command);
}

package com.workflowplatform.core.usertask.application.port.in;

import com.workflowplatform.core.usertask.application.command.ClaimUserTaskCommand;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;

public interface ClaimUserTaskUseCase {
    UserTaskDetailView execute(ClaimUserTaskCommand command);
}

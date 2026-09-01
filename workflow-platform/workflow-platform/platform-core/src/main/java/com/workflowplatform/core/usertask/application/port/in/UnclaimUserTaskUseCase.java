package com.workflowplatform.core.usertask.application.port.in;

import com.workflowplatform.core.usertask.application.command.UnclaimUserTaskCommand;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;

public interface UnclaimUserTaskUseCase {
    UserTaskDetailView execute(UnclaimUserTaskCommand command);
}

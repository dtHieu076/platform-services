package com.workflowplatform.core.usertask.application.port.in;

import com.workflowplatform.core.usertask.application.command.AssignUserTaskCommand;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;

public interface AssignUserTaskUseCase {
    UserTaskDetailView execute(AssignUserTaskCommand command);
}

package com.workflowplatform.core.usertask.application.port.in;

import com.workflowplatform.core.usertask.application.command.CompleteUserTaskCommand;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;

public interface CompleteUserTaskUseCase {
    UserTaskDetailView execute(CompleteUserTaskCommand command);
}

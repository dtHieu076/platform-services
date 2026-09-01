package com.workflowplatform.core.usertask.application.port.in;

import com.workflowplatform.core.usertask.application.query.GetUserTaskByIdQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;

public interface GetUserTaskByIdUseCase {
    UserTaskDetailView execute(GetUserTaskByIdQuery query);
}

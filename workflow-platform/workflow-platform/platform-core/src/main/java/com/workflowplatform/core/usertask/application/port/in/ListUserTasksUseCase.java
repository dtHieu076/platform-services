package com.workflowplatform.core.usertask.application.port.in;

import com.workflowplatform.core.usertask.application.query.ListUserTasksQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskPageView;

public interface ListUserTasksUseCase {
    UserTaskPageView execute(ListUserTasksQuery query);
}

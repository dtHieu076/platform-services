package com.workflowplatform.core.usertask.application.port.in;

import com.workflowplatform.core.usertask.application.query.LookupUserTasksQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskLookupView;
import java.util.List;

public interface LookupUserTasksUseCase {
    List<UserTaskLookupView> execute(LookupUserTasksQuery query);
}

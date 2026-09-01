package com.workflowplatform.core.usertask.application.port.out;

import com.workflowplatform.core.usertask.application.query.GetUserTaskByIdQuery;
import com.workflowplatform.core.usertask.application.query.ListUserTasksQuery;
import com.workflowplatform.core.usertask.application.query.LookupUserTasksQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import com.workflowplatform.core.usertask.application.view.UserTaskLookupView;
import com.workflowplatform.core.usertask.application.view.UserTaskPageView;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface UserTaskQueryPort {
    UserTaskPageView list(UUID environmentId, ListUserTasksQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds);
    Optional<UserTaskDetailView> getById(UUID environmentId, GetUserTaskByIdQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds);
    List<UserTaskLookupView> lookup(UUID environmentId, LookupUserTasksQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds);
}

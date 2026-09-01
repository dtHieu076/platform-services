package com.workflowplatform.core.usertask.application.usecase;

import com.workflowplatform.core.usertask.application.port.in.ListUserTasksUseCase;
import com.workflowplatform.core.usertask.application.port.out.CurrentUserTaskActorPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskQueryPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskScopeAuthorizationPort;
import com.workflowplatform.core.usertask.application.query.ListUserTasksQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskPageView;

public final class ListUserTasksHandler implements ListUserTasksUseCase {
    private final UserTaskEnvironmentPort environments;
    private final CurrentUserTaskActorPort currentActor;
    private final UserTaskScopeAuthorizationPort authorization;
    private final UserTaskQueryPort tasks;

    public ListUserTasksHandler(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization, UserTaskQueryPort tasks) {
        this.environments = environments;
        this.currentActor = currentActor;
        this.authorization = authorization;
        this.tasks = tasks;
    }

    @Override
    public UserTaskPageView execute(ListUserTasksQuery query) {
        var environmentId = environments.resolve(query.environment());
        var platformAdmin = currentActor.platformAdmin();
        var scopedTeamIds = currentActor.scopedTeamIds();
        authorization.requireReadableUserTaskScope(platformAdmin, scopedTeamIds);
        return tasks.list(environmentId, query, platformAdmin, scopedTeamIds);
    }
}

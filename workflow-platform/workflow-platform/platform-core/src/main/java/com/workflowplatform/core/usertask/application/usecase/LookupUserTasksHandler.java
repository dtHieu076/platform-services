package com.workflowplatform.core.usertask.application.usecase;

import com.workflowplatform.core.usertask.application.port.in.LookupUserTasksUseCase;
import com.workflowplatform.core.usertask.application.port.out.CurrentUserTaskActorPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskQueryPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskScopeAuthorizationPort;
import com.workflowplatform.core.usertask.application.query.LookupUserTasksQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskLookupView;
import java.util.List;

public final class LookupUserTasksHandler implements LookupUserTasksUseCase {
    private final UserTaskEnvironmentPort environments;
    private final CurrentUserTaskActorPort currentActor;
    private final UserTaskScopeAuthorizationPort authorization;
    private final UserTaskQueryPort tasks;

    public LookupUserTasksHandler(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization, UserTaskQueryPort tasks) {
        this.environments = environments;
        this.currentActor = currentActor;
        this.authorization = authorization;
        this.tasks = tasks;
    }

    @Override
    public List<UserTaskLookupView> execute(LookupUserTasksQuery query) {
        var environmentId = environments.resolve(query.environment());
        var platformAdmin = currentActor.platformAdmin();
        var scopedTeamIds = currentActor.scopedTeamIds();
        authorization.requireReadableUserTaskScope(platformAdmin, scopedTeamIds);
        return tasks.lookup(environmentId, query, platformAdmin, scopedTeamIds);
    }
}

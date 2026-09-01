package com.workflowplatform.core.usertask.application.usecase;

import com.workflowplatform.core.usertask.application.port.in.GetUserTaskByIdUseCase;
import com.workflowplatform.core.usertask.application.port.out.CurrentUserTaskActorPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskQueryPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskScopeAuthorizationPort;
import com.workflowplatform.core.usertask.application.query.GetUserTaskByIdQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import java.util.Objects;

public final class GetUserTaskByIdHandler implements GetUserTaskByIdUseCase {
    private final UserTaskEnvironmentPort environments;
    private final CurrentUserTaskActorPort currentActor;
    private final UserTaskScopeAuthorizationPort authorization;
    private final UserTaskQueryPort tasks;

    public GetUserTaskByIdHandler(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization, UserTaskQueryPort tasks) {
        this.environments = environments;
        this.currentActor = currentActor;
        this.authorization = authorization;
        this.tasks = tasks;
    }

    @Override
    public UserTaskDetailView execute(GetUserTaskByIdQuery query) {
        Objects.requireNonNull(query.userTaskId(), "userTaskId");
        var environmentId = environments.resolve(query.environment());
        var platformAdmin = currentActor.platformAdmin();
        var scopedTeamIds = currentActor.scopedTeamIds();
        authorization.requireReadableUserTaskScope(platformAdmin, scopedTeamIds);
        return tasks.getById(environmentId, query, platformAdmin, scopedTeamIds).orElseThrow();
    }
}

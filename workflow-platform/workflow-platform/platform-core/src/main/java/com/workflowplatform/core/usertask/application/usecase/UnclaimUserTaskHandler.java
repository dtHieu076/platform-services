package com.workflowplatform.core.usertask.application.usecase;

import com.workflowplatform.core.usertask.application.command.UnclaimUserTaskCommand;
import com.workflowplatform.core.usertask.application.mapper.UserTaskDetailViewMapper;
import com.workflowplatform.core.usertask.application.port.in.UnclaimUserTaskUseCase;
import com.workflowplatform.core.usertask.application.port.out.CurrentUserTaskActorPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskAuditPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskRepositoryPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskScopeAuthorizationPort;
import com.workflowplatform.core.usertask.application.port.out.ZeebeUserTaskCommandPort;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import com.workflowplatform.core.usertask.domain.policy.UserTaskUnclaimPolicy;

public final class UnclaimUserTaskHandler implements UnclaimUserTaskUseCase {
    private final UserTaskEnvironmentPort environments;
    private final CurrentUserTaskActorPort currentActor;
    private final UserTaskScopeAuthorizationPort authorization;
    private final UserTaskRepositoryPort repository;
    private final ZeebeUserTaskCommandPort zeebe;
    private final UserTaskAuditPort audit;
    private final UserTaskUnclaimPolicy policy;
    private final UserTaskDetailViewMapper mapper;

    public UnclaimUserTaskHandler(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization,
        UserTaskRepositoryPort repository, ZeebeUserTaskCommandPort zeebe, UserTaskAuditPort audit, UserTaskUnclaimPolicy policy,
        UserTaskDetailViewMapper mapper) {
        this.environments = environments;
        this.currentActor = currentActor;
        this.authorization = authorization;
        this.repository = repository;
        this.zeebe = zeebe;
        this.audit = audit;
        this.policy = policy;
        this.mapper = mapper;
    }

    @Override
    public UserTaskDetailView execute(UnclaimUserTaskCommand command) {
        var environmentId = environments.resolve(command.environment());
        var platformAdmin = currentActor.platformAdmin();
        var scopedTeamIds = currentActor.scopedTeamIds();
        authorization.requireWritableUserTaskScope(platformAdmin, scopedTeamIds);
        var before = repository.findById(environmentId, command.userTaskId()).orElseThrow();
        policy.validate(before);
        zeebe.unclaim(before.zeebeUserTaskKey().value());
        var saved = repository.save(before.unclaim());
        audit.recordUnclaimed(environmentId, before, saved, command.reason());
        return mapper.toDetail(saved);
    }
}

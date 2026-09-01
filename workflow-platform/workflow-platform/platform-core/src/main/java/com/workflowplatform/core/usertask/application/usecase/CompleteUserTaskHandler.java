package com.workflowplatform.core.usertask.application.usecase;

import com.workflowplatform.core.usertask.application.command.CompleteUserTaskCommand;
import com.workflowplatform.core.usertask.application.mapper.UserTaskDetailViewMapper;
import com.workflowplatform.core.usertask.application.port.in.CompleteUserTaskUseCase;
import com.workflowplatform.core.usertask.application.port.out.CurrentUserTaskActorPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskAuditPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskRepositoryPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskScopeAuthorizationPort;
import com.workflowplatform.core.usertask.application.port.out.ZeebeUserTaskCommandPort;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import com.workflowplatform.core.usertask.domain.policy.UserTaskCompletionPolicy;
import com.workflowplatform.core.usertask.domain.valueobject.UserTaskAction;
import java.time.Clock;

public final class CompleteUserTaskHandler implements CompleteUserTaskUseCase {
    private final UserTaskEnvironmentPort environments;
    private final CurrentUserTaskActorPort currentActor;
    private final UserTaskScopeAuthorizationPort authorization;
    private final UserTaskRepositoryPort repository;
    private final ZeebeUserTaskCommandPort zeebe;
    private final UserTaskAuditPort audit;
    private final UserTaskCompletionPolicy policy;
    private final UserTaskDetailViewMapper mapper;
    private final Clock clock;

    public CompleteUserTaskHandler(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization,
        UserTaskRepositoryPort repository, ZeebeUserTaskCommandPort zeebe, UserTaskAuditPort audit, UserTaskCompletionPolicy policy,
        UserTaskDetailViewMapper mapper, Clock clock) {
        this.environments = environments;
        this.currentActor = currentActor;
        this.authorization = authorization;
        this.repository = repository;
        this.zeebe = zeebe;
        this.audit = audit;
        this.policy = policy;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Override
    public UserTaskDetailView execute(CompleteUserTaskCommand command) {
        var environmentId = environments.resolve(command.environment());
        var platformAdmin = currentActor.platformAdmin();
        var scopedTeamIds = currentActor.scopedTeamIds();
        authorization.requireWritableUserTaskScope(platformAdmin, scopedTeamIds);
        var before = repository.findById(environmentId, command.userTaskId()).orElseThrow();
        policy.validate(before);
        var action = UserTaskAction.of(command.action());
        zeebe.complete(before.zeebeUserTaskKey().value(), command.variables(), action == null ? null : action.value());
        var saved = repository.save(before.complete(command.variables(), action, clock.instant()));
        audit.recordCompleted(environmentId, before, saved, command.reason());
        return mapper.toDetail(saved);
    }
}

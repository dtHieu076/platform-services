package com.workflowplatform.core.usertask.application.usecase;

import com.workflowplatform.core.usertask.application.command.AssignUserTaskCommand;
import com.workflowplatform.core.usertask.application.mapper.UserTaskDetailViewMapper;
import com.workflowplatform.core.usertask.application.port.in.AssignUserTaskUseCase;
import com.workflowplatform.core.usertask.application.port.out.CurrentUserTaskActorPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskAuditPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskRepositoryPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskScopeAuthorizationPort;
import com.workflowplatform.core.usertask.application.port.out.ZeebeUserTaskCommandPort;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import com.workflowplatform.core.usertask.domain.policy.UserTaskAssignmentPolicy;
import com.workflowplatform.core.usertask.domain.valueobject.Assignee;
import java.time.Clock;

public final class AssignUserTaskHandler implements AssignUserTaskUseCase {
    private final UserTaskEnvironmentPort environments;
    private final CurrentUserTaskActorPort currentActor;
    private final UserTaskScopeAuthorizationPort authorization;
    private final UserTaskRepositoryPort repository;
    private final ZeebeUserTaskCommandPort zeebe;
    private final UserTaskAuditPort audit;
    private final UserTaskAssignmentPolicy policy;
    private final UserTaskDetailViewMapper mapper;
    private final Clock clock;

    public AssignUserTaskHandler(UserTaskEnvironmentPort environments, CurrentUserTaskActorPort currentActor, UserTaskScopeAuthorizationPort authorization,
        UserTaskRepositoryPort repository, ZeebeUserTaskCommandPort zeebe, UserTaskAuditPort audit, UserTaskAssignmentPolicy policy,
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
    public UserTaskDetailView execute(AssignUserTaskCommand command) {
        var environmentId = environments.resolve(command.environment());
        var platformAdmin = currentActor.platformAdmin();
        var scopedTeamIds = currentActor.scopedTeamIds();
        authorization.requireWritableUserTaskScope(platformAdmin, scopedTeamIds);
        var before = repository.findById(environmentId, command.userTaskId()).orElseThrow();
        var assignee = Assignee.of(command.assignee());
        policy.validate(before, assignee);
        zeebe.assign(before.zeebeUserTaskKey().value(), assignee.value());
        var saved = repository.save(before.assignTo(assignee, clock.instant()));
        audit.recordAssigned(environmentId, before, saved, command.reason());
        return mapper.toDetail(saved);
    }
}

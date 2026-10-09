package com.workflowplatform.core.usertask.application.usecase;

import com.workflowplatform.core.shared.application.port.out.ClockPort;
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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class AssignUserTaskHandler implements AssignUserTaskUseCase {
  private final UserTaskEnvironmentPort environments;
  private final CurrentUserTaskActorPort currentActor;
  private final UserTaskScopeAuthorizationPort authorization;
  private final UserTaskRepositoryPort repository;
  private final ZeebeUserTaskCommandPort zeebe;
  private final UserTaskAuditPort audit;
  private final UserTaskAssignmentPolicy policy;
  private final UserTaskDetailViewMapper mapper;
  private final ClockPort clock;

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
    var saved = repository.save(before.assignTo(assignee, clock.now()));
    audit.recordAssigned(environmentId, before, saved, command.reason());
    return mapper.toDetail(saved);
  }
}

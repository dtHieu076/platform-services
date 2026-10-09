package com.workflowplatform.core.usertask.application.usecase;

import com.workflowplatform.core.shared.application.port.out.ClockPort;
import com.workflowplatform.core.usertask.application.command.ClaimUserTaskCommand;
import com.workflowplatform.core.usertask.application.mapper.UserTaskDetailViewMapper;
import com.workflowplatform.core.usertask.application.port.in.ClaimUserTaskUseCase;
import com.workflowplatform.core.usertask.application.port.out.CurrentUserTaskActorPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskAuditPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskRepositoryPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskScopeAuthorizationPort;
import com.workflowplatform.core.usertask.application.port.out.ZeebeUserTaskCommandPort;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import com.workflowplatform.core.usertask.domain.policy.UserTaskClaimPolicy;
import com.workflowplatform.core.usertask.domain.valueobject.Assignee;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class ClaimUserTaskHandler implements ClaimUserTaskUseCase {
  private final UserTaskEnvironmentPort environments;
  private final CurrentUserTaskActorPort currentActor;
  private final UserTaskScopeAuthorizationPort authorization;
  private final UserTaskRepositoryPort repository;
  private final ZeebeUserTaskCommandPort zeebe;
  private final UserTaskAuditPort audit;
  private final UserTaskClaimPolicy policy;
  private final UserTaskDetailViewMapper mapper;
  private final ClockPort clock;

  @Override
  public UserTaskDetailView execute(ClaimUserTaskCommand command) {
    var environmentId = environments.resolve(command.environment());
    var platformAdmin = currentActor.platformAdmin();
    var scopedTeamIds = currentActor.scopedTeamIds();
    authorization.requireWritableUserTaskScope(platformAdmin, scopedTeamIds);
    var before = repository.findById(environmentId, command.userTaskId()).orElseThrow();
    var assignee = Assignee.of(currentActor.currentActorName());
    policy.validate(before, assignee);
    zeebe.claim(before.zeebeUserTaskKey().value(), assignee.value());
    var saved = repository.save(before.claimBy(assignee, clock.now()));
    audit.recordClaimed(environmentId, before, saved, command.reason());
    return mapper.toDetail(saved);
  }
}

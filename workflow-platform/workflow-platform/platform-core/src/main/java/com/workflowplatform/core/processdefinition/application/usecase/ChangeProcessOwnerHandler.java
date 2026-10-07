package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.command.ChangeProcessOwnerCommand;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionViewMapper;
import com.workflowplatform.core.processdefinition.application.port.in.ChangeProcessOwnerUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionAuditPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionRepositoryPort;
import com.workflowplatform.core.processdefinition.application.port.out.TeamLookupPort;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import com.workflowplatform.core.processdefinition.domain.policy.ProcessOwnerPolicy;
import java.time.Clock;
import java.util.List;

public final class ChangeProcessOwnerHandler implements ChangeProcessOwnerUseCase {

  private final ProcessDefinitionRepositoryPort definitions;
  private final TeamLookupPort teams;
  private final ProcessDefinitionAuditPort audit;
  private final ProcessOwnerPolicy policy;
  private final ProcessDefinitionViewMapper mapper;
  private final Clock clock;

  public ChangeProcessOwnerHandler(
      ProcessDefinitionRepositoryPort definitions,
      TeamLookupPort teams,
      ProcessDefinitionAuditPort audit,
      ProcessOwnerPolicy policy,
      ProcessDefinitionViewMapper mapper,
      Clock clock) {
    this.definitions = definitions;
    this.teams = teams;
    this.audit = audit;
    this.policy = policy;
    this.mapper = mapper;
    this.clock = clock;
  }

  @Override
  public ProcessDefinitionDetailView execute(ChangeProcessOwnerCommand input) {
    policy.validateOwner(input.ownerTeamId(), teams.exists(input.ownerTeamId()));

    var saved =
        definitions.save(
            definitions
                .findById(input.processDefinitionId())
                .orElseThrow()
                .changeOwner(input.ownerTeamId(), clock.instant()));

    audit.ownerChanged(input.actorId(), saved.id().value(), input.ownerTeamId());

    return mapper.toDetail(
        saved,
        teams.displayName(input.ownerTeamId()),
        List.of(),
        List.of(),
        ProcessDefinitionDetailView.ProcessInstanceStats.EMPTY);
  }
}

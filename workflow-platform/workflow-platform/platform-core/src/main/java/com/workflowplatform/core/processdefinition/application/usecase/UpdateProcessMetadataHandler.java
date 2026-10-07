package com.workflowplatform.core.processdefinition.application.usecase;

import com.workflowplatform.core.processdefinition.application.command.UpdateProcessMetadataCommand;
import com.workflowplatform.core.processdefinition.application.mapper.ProcessDefinitionViewMapper;
import com.workflowplatform.core.processdefinition.application.port.in.UpdateProcessMetadataUseCase;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionAuditPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessDefinitionRepositoryPort;
import com.workflowplatform.core.processdefinition.application.port.out.ProcessTagRepositoryPort;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import com.workflowplatform.core.processdefinition.domain.policy.ProcessMetadataPolicy;
import java.time.Clock;
import java.util.List;

public final class UpdateProcessMetadataHandler implements UpdateProcessMetadataUseCase {

  private final ProcessDefinitionRepositoryPort definitions;
  private final ProcessTagRepositoryPort tags;
  private final ProcessDefinitionAuditPort audit;
  private final ProcessMetadataPolicy policy;
  private final ProcessDefinitionViewMapper mapper;
  private final Clock clock;

  public UpdateProcessMetadataHandler(
      ProcessDefinitionRepositoryPort definitions,
      ProcessTagRepositoryPort tags,
      ProcessDefinitionAuditPort audit,
      ProcessMetadataPolicy policy,
      ProcessDefinitionViewMapper mapper,
      Clock clock) {
    this.definitions = definitions;
    this.tags = tags;
    this.audit = audit;
    this.policy = policy;
    this.mapper = mapper;
    this.clock = clock;
  }

  @Override
  public ProcessDefinitionDetailView execute(UpdateProcessMetadataCommand input) {
    policy.validate(input.tags());

    var saved =
        definitions.save(
            definitions
                .findById(input.processDefinitionId())
                .orElseThrow()
                .updateMetadata(input.description(), clock.instant()));

    List<String> nextTags = input.tags() == null ? List.of() : input.tags();
    tags.replaceTags(saved.id().value(), nextTags);

    audit.metadataUpdated(input.actorId(), saved.id().value());

    return mapper.toDetail(
        saved, null, nextTags, List.of(), ProcessDefinitionDetailView.ProcessInstanceStats.EMPTY);
  }
}

package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineAppendPort;
import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceTimelineEventJpaEntity;
import com.workflowplatform.core.processinstance.infrastructure.persistence.mapper.ProcessInstanceTimelineEventJpaMapper;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceTimelineEventSpringDataRepository;
import java.util.Objects;
import java.util.UUID;

public final class JpaProcessInstanceTimelineAppendAdapter
    implements ProcessInstanceTimelineAppendPort {

  private final ProcessInstanceTimelineEventSpringDataRepository repository;
  private final ProcessInstanceTimelineEventJpaMapper mapper;

  public JpaProcessInstanceTimelineAppendAdapter(
      ProcessInstanceTimelineEventSpringDataRepository repository,
      ProcessInstanceTimelineEventJpaMapper mapper) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.mapper = Objects.requireNonNull(mapper, "mapper");
  }

  @Override
  public UUID append(AppendTimelineEventCommand command) {
    Objects.requireNonNull(command, "command");

    // Idempotency cho Zeebe replay: nếu position đã tồn tại → skip.
    if (command.zeebePosition() != null
        && repository.existsByProcessInstanceIdAndZeebePosition(
            command.processInstanceId(), command.zeebePosition())) {
      return null;
    }

    ProcessInstanceTimelineEventJpaEntity entity = mapper.toEntity(command);
    return repository.save(entity).getId();
  }
}

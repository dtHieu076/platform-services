package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import com.workflowplatform.core.processinstance.application.command.SuspendProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.mapper.ProcessInstanceViewMapper;
import com.workflowplatform.core.processinstance.application.port.in.SuspendProcessInstanceUseCase;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventSource;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventType;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.util.Map;

public final class SuspendProcessInstanceHandler implements SuspendProcessInstanceUseCase {
  private final ProcessInstanceRepositoryPort repo;
  private final AuditLogPort audit;
  private final ProcessInstanceViewMapper mapper;
  private final ProcessInstanceTimelineAppendPort timeline;
  private final ClockPort clock;

  public SuspendProcessInstanceHandler(
      ProcessInstanceRepositoryPort repo,
      AuditLogPort audit,
      ProcessInstanceViewMapper mapper,
      ProcessInstanceTimelineAppendPort timeline,
      ClockPort clock) {
    this.repo = repo;
    this.audit = audit;
    this.mapper = mapper;
    this.timeline = timeline;
    this.clock = clock;
  }

  public ProcessInstanceView execute(SuspendProcessInstanceCommand input) {
    var saved =
        repo.save(
            repo.findByIdAndEnvironment(input.processInstanceId(), input.environmentId())
                .orElseThrow()
                .suspend());
    audit.record(
        input.environmentId(), "instance.suspend", saved.id().value(), null, input.actorId(), null);

    timeline.append(
        AppendTimelineEventCommand.builder()
            .processInstanceId(saved.id().value())
            .environmentId(input.environmentId())
            .occurredAt(clock.now())
            .eventType(TimelineEventType.INSTANCE_SUSPENDED)
            .source(TimelineEventSource.CORE)
            .actorId(input.actorId())
            .metadata(Map.of())
            .build());
    return mapper.toView(saved);
  }
}

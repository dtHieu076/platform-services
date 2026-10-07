package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import com.workflowplatform.core.processinstance.application.command.TerminateProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.mapper.ProcessInstanceViewMapper;
import com.workflowplatform.core.processinstance.application.port.in.TerminateProcessInstanceUseCase;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import com.workflowplatform.core.processinstance.domain.policy.TerminateProcessInstancePolicy;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventSource;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventType;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.util.Map;

public final class TerminateProcessInstanceHandler implements TerminateProcessInstanceUseCase {
  private final ProcessInstanceRepositoryPort repo;
  private final ZeebeProcessInstanceCommandPort zeebe;
  private final AuditLogPort audit;
  private final TerminateProcessInstancePolicy policy;
  private final ProcessInstanceViewMapper mapper;
  private final ClockPort clock;
  private final ProcessInstanceTimelineAppendPort timeline;

  public TerminateProcessInstanceHandler(
      ProcessInstanceRepositoryPort repo,
      ZeebeProcessInstanceCommandPort zeebe,
      AuditLogPort audit,
      TerminateProcessInstancePolicy policy,
      ProcessInstanceViewMapper mapper,
      ClockPort clock,
      ProcessInstanceTimelineAppendPort timeline) {
    this.repo = repo;
    this.zeebe = zeebe;
    this.audit = audit;
    this.policy = policy;
    this.mapper = mapper;
    this.timeline = timeline;
    this.clock = clock;
  }

  public ProcessInstanceView execute(TerminateProcessInstanceCommand input) {
    var current =
        repo.findByIdAndEnvironment(input.processInstanceId(), input.environmentId()).orElseThrow();

    policy.validate(current.status().ended(), Boolean.TRUE.equals(input.confirm()), input.reason());

    zeebe.cancel(current.zeebeProcessInstanceKey().value());

    var saved = repo.save(current.terminate(input.reason(), clock.now()));

    audit.record(
        input.environmentId(),
        "instance.terminate",
        saved.id().value(),
        input.reason(),
        input.actorId(),
        null);

    timeline.append(
        AppendTimelineEventCommand.builder()
            .processInstanceId(saved.id().value())
            .environmentId(input.environmentId())
            .occurredAt(clock.now())
            .eventType(TimelineEventType.INSTANCE_TERMINATED)
            .source(TimelineEventSource.CORE)
            .actorId(input.actorId())
            .metadata(Map.of("reason", input.reason() == null ? "" : input.reason()))
            .build());

    return mapper.toView(saved);
  }
}

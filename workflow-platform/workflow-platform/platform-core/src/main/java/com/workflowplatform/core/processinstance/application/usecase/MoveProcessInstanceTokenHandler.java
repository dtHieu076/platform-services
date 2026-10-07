package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import com.workflowplatform.core.processinstance.application.command.MoveProcessInstanceTokenCommand;
import com.workflowplatform.core.processinstance.application.port.in.MoveProcessInstanceTokenUseCase;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.view.MoveTokenView;
import com.workflowplatform.core.processinstance.domain.policy.TokenMovePolicy;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventSource;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventType;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.util.Map;

public final class MoveProcessInstanceTokenHandler implements MoveProcessInstanceTokenUseCase {
  private final ProcessInstanceRepositoryPort repo;
  private final ZeebeProcessInstanceModificationPort zeebe;
  private final AuditLogPort audit;
  private final TokenMovePolicy policy;
  private final ClockPort clock;
  private final ProcessInstanceTimelineAppendPort timeline;

  public MoveProcessInstanceTokenHandler(
      ProcessInstanceRepositoryPort repo,
      ZeebeProcessInstanceModificationPort zeebe,
      AuditLogPort audit,
      TokenMovePolicy policy,
      ClockPort clock,
      ProcessInstanceTimelineAppendPort timeline) {
    this.repo = repo;
    this.zeebe = zeebe;
    this.audit = audit;
    this.policy = policy;
    this.clock = clock;
    this.timeline = timeline;
  }

  public MoveTokenView execute(MoveProcessInstanceTokenCommand input) {
    var instance =
        repo.findByIdAndEnvironment(input.processInstanceId(), input.environmentId()).orElseThrow();

    policy.validate(
        instance.status().ended(), Boolean.TRUE.equals(input.confirm()), input.reason());

    zeebe.moveToken(
        instance.zeebeProcessInstanceKey().value(),
        input.fromElementInstanceKey(),
        input.toElementId(),
        Boolean.TRUE.equals(input.cancelCurrentToken()));

    audit.record(
        input.environmentId(),
        "instance.token_move",
        instance.id().value(),
        input.reason(),
        input.actorId(),
        null);

    timeline.append(
        AppendTimelineEventCommand.builder()
            .processInstanceId(instance.id().value())
            .environmentId(input.environmentId())
            .occurredAt(clock.now())
            .eventType(TimelineEventType.TOKEN_MOVED)
            .source(TimelineEventSource.CORE)
            .actorId(input.actorId())
            .elementInstanceKey(input.fromElementInstanceKey())
            .elementId(input.toElementId())
            .metadata(
                Map.of(
                    "fromElementId", input.fromElementId() == null ? "" : input.fromElementId(),
                    "toElementId", input.toElementId() == null ? "" : input.toElementId(),
                    "cancelCurrentToken", Boolean.TRUE.equals(input.cancelCurrentToken())))
            .build());

    return new MoveTokenView(
        input.fromElementInstanceKey(), input.fromElementId(), input.toElementId(), clock.now());
  }
}

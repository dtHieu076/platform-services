package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.AppendTimelineEventCommand;
import com.workflowplatform.core.processinstance.application.command.UpdateProcessInstanceVariableCommand;
import com.workflowplatform.core.processinstance.application.port.in.UpdateProcessInstanceVariableUseCase;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.view.VariableOverrideView;
import com.workflowplatform.core.processinstance.domain.policy.VariableOverridePolicy;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventSource;
import com.workflowplatform.core.processinstance.domain.valueobject.TimelineEventType;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UpdateProcessInstanceVariableHandler
    implements UpdateProcessInstanceVariableUseCase {
  private final ProcessInstanceRepositoryPort repo;
  private final ZeebeProcessInstanceCommandPort zeebe;
  private final AuditLogPort audit;
  private final VariableOverridePolicy policy;
  private final ClockPort clock;
  private final ProcessInstanceTimelineAppendPort timeline;

  public VariableOverrideView execute(UpdateProcessInstanceVariableCommand input) {
    var instance =
        repo.findByIdAndEnvironment(input.processInstanceId(), input.environmentId()).orElseThrow();

    policy.validate(
        instance.status().ended(), Boolean.TRUE.equals(input.confirm()), input.reason());

    zeebe.setVariable(
        instance.zeebeProcessInstanceKey().value(),
        input.variableName(),
        input.newValue(),
        input.scopeElementInstanceKey());

    audit.record(
        input.environmentId(),
        "instance.variable_update",
        instance.id().value(),
        input.reason(),
        input.actorId(),
        null);

    timeline.append(
        AppendTimelineEventCommand.builder()
            .processInstanceId(instance.id().value())
            .environmentId(input.environmentId())
            .occurredAt(clock.now())
            .eventType(TimelineEventType.VARIABLE_OVERRIDDEN)
            .source(TimelineEventSource.CORE)
            .actorId(input.actorId())
            .elementInstanceKey(input.scopeElementInstanceKey())
            .variablesEmitted(Map.of(input.variableName(), input.newValue()))
            .metadata(Map.of("reason", input.reason() == null ? "" : input.reason()))
            .build());

    return new VariableOverrideView(input.variableName(), input.newValue(), clock.now());
  }
}

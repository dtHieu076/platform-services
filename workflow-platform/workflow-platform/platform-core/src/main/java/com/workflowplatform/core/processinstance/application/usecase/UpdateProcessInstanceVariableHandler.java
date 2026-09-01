package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.UpdateProcessInstanceVariableCommand;
import com.workflowplatform.core.processinstance.application.port.in.UpdateProcessInstanceVariableUseCase;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.view.VariableOverrideView;
import com.workflowplatform.core.processinstance.domain.policy.VariableOverridePolicy;
import java.time.Clock;

public final class UpdateProcessInstanceVariableHandler implements UpdateProcessInstanceVariableUseCase {
 private final ProcessInstanceRepositoryPort repo; private final ZeebeProcessInstanceCommandPort zeebe; private final AuditLogPort audit; private final VariableOverridePolicy policy; private final Clock clock;
 public UpdateProcessInstanceVariableHandler(ProcessInstanceRepositoryPort repo, ZeebeProcessInstanceCommandPort zeebe, AuditLogPort audit, VariableOverridePolicy policy, Clock clock) { this.repo=repo; this.zeebe=zeebe; this.audit=audit; this.policy=policy; this.clock=clock; }
 public VariableOverrideView execute(UpdateProcessInstanceVariableCommand input) { var instance=repo.findByIdAndEnvironment(input.processInstanceId(), input.environmentId()).orElseThrow(); policy.validate(instance.status().ended(), Boolean.TRUE.equals(input.confirm()), input.reason()); zeebe.setVariable(instance.zeebeProcessInstanceKey().value(), input.variableName(), input.newValue(), input.scopeElementInstanceKey()); audit.record("instance.variable_update", instance.id().value(), input.reason(), input.actorId()); return new VariableOverrideView(input.variableName(), input.newValue(), clock.instant()); }
}

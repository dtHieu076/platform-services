package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.TerminateProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.mapper.ProcessInstanceViewMapper;
import com.workflowplatform.core.processinstance.application.port.in.TerminateProcessInstanceUseCase;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import com.workflowplatform.core.processinstance.domain.policy.TerminateProcessInstancePolicy;
import java.time.Clock;

public final class TerminateProcessInstanceHandler implements TerminateProcessInstanceUseCase {
 private final ProcessInstanceRepositoryPort repo; private final ZeebeProcessInstanceCommandPort zeebe; private final AuditLogPort audit; private final TerminateProcessInstancePolicy policy; private final ProcessInstanceViewMapper mapper; private final Clock clock;
 public TerminateProcessInstanceHandler(ProcessInstanceRepositoryPort repo, ZeebeProcessInstanceCommandPort zeebe, AuditLogPort audit, TerminateProcessInstancePolicy policy, ProcessInstanceViewMapper mapper, Clock clock) { this.repo=repo; this.zeebe=zeebe; this.audit=audit; this.policy=policy; this.mapper=mapper; this.clock=clock; }
 public ProcessInstanceView execute(TerminateProcessInstanceCommand input) { var current=repo.findByIdAndEnvironment(input.processInstanceId(), input.environmentId()).orElseThrow(); policy.validate(current.status().ended(), Boolean.TRUE.equals(input.confirm()), input.reason()); zeebe.cancel(current.zeebeProcessInstanceKey().value()); var saved=repo.save(current.terminate(input.reason(), clock.instant())); audit.record("instance.terminate", saved.id().value(), input.reason(), input.actorId()); return mapper.toView(saved); }
}

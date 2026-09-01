package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.StartProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.mapper.ProcessInstanceViewMapper;
import com.workflowplatform.core.processinstance.application.port.in.StartProcessInstanceUseCase;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import com.workflowplatform.core.processinstance.domain.model.ProcessInstance;
import com.workflowplatform.core.processinstance.domain.policy.StartProcessInstancePolicy;
import java.time.Clock;

public final class StartProcessInstanceHandler implements StartProcessInstanceUseCase {
 private final ProcessDefinitionLookupPort definitions; private final ZeebeProcessInstanceCommandPort zeebe; private final ProcessInstanceRepositoryPort instances; private final AuditLogPort audit; private final StartProcessInstancePolicy policy; private final ProcessInstanceViewMapper mapper; private final Clock clock;
 public StartProcessInstanceHandler(ProcessDefinitionLookupPort definitions, ZeebeProcessInstanceCommandPort zeebe, ProcessInstanceRepositoryPort instances, AuditLogPort audit, StartProcessInstancePolicy policy, ProcessInstanceViewMapper mapper, Clock clock) { this.definitions=definitions; this.zeebe=zeebe; this.instances=instances; this.audit=audit; this.policy=policy; this.mapper=mapper; this.clock=clock; }
 public ProcessInstanceView execute(StartProcessInstanceCommand input) { var d=definitions.requireActiveByProcessKey(input.environmentId(), input.processKey()); policy.validate(d.active(), true); var started=zeebe.start(input.processKey(), input.variables(), input.businessKey()); var saved=instances.save(ProcessInstance.create(input.environmentId(), d.processDefinitionId(), d.latestVersion(), d.processKey(), input.businessKey(), started.zeebeProcessInstanceKey(), input.startedByServiceId()==null?"user":"service", input.actorUserId(), input.startedByServiceId(), input.variables(), clock.instant())); audit.record("instance.start", saved.id().value(), null, input.actorUserId()); return mapper.toView(saved); }
}

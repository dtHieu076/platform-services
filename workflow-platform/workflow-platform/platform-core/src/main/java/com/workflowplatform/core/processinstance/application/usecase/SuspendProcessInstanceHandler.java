package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.SuspendProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.mapper.ProcessInstanceViewMapper;
import com.workflowplatform.core.processinstance.application.port.in.SuspendProcessInstanceUseCase;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;

public final class SuspendProcessInstanceHandler implements SuspendProcessInstanceUseCase {
 private final ProcessInstanceRepositoryPort repo; private final AuditLogPort audit; private final ProcessInstanceViewMapper mapper;
 public SuspendProcessInstanceHandler(ProcessInstanceRepositoryPort repo, AuditLogPort audit, ProcessInstanceViewMapper mapper) { this.repo=repo; this.audit=audit; this.mapper=mapper; }
 public ProcessInstanceView execute(SuspendProcessInstanceCommand input) { var saved=repo.save(repo.findByIdAndEnvironment(input.processInstanceId(), input.environmentId()).orElseThrow().suspend()); audit.record("instance.suspend", saved.id().value(), null, input.actorId()); return mapper.toView(saved); }
}

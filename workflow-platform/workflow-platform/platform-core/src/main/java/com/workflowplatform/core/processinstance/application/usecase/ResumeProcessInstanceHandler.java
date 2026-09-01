package com.workflowplatform.core.processinstance.application.usecase;

import com.workflowplatform.core.processinstance.application.command.ResumeProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.mapper.ProcessInstanceViewMapper;
import com.workflowplatform.core.processinstance.application.port.in.ResumeProcessInstanceUseCase;
import com.workflowplatform.core.processinstance.application.port.out.*;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;

public final class ResumeProcessInstanceHandler implements ResumeProcessInstanceUseCase {
 private final ProcessInstanceRepositoryPort repo; private final AuditLogPort audit; private final ProcessInstanceViewMapper mapper;
 public ResumeProcessInstanceHandler(ProcessInstanceRepositoryPort repo, AuditLogPort audit, ProcessInstanceViewMapper mapper) { this.repo=repo; this.audit=audit; this.mapper=mapper; }
 public ProcessInstanceView execute(ResumeProcessInstanceCommand input) { var saved=repo.save(repo.findByIdAndEnvironment(input.processInstanceId(), input.environmentId()).orElseThrow().resume()); audit.record("instance.resume", saved.id().value(), null, input.actorId()); return mapper.toView(saved); }
}

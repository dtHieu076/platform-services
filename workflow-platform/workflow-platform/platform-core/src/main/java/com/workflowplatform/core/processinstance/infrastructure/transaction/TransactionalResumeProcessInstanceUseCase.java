package com.workflowplatform.core.processinstance.infrastructure.transaction;

import com.workflowplatform.core.processinstance.application.port.in.ResumeProcessInstanceUseCase;
import com.workflowplatform.core.processinstance.application.command.ResumeProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalResumeProcessInstanceUseCase implements ResumeProcessInstanceUseCase { private final ResumeProcessInstanceUseCase delegate; public TransactionalResumeProcessInstanceUseCase(ResumeProcessInstanceUseCase delegate){this.delegate=delegate;} @Transactional public ProcessInstanceView execute(ResumeProcessInstanceCommand input){return delegate.execute(input);} }

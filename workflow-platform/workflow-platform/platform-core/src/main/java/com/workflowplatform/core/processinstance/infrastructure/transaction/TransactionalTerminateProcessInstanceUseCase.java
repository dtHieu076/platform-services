package com.workflowplatform.core.processinstance.infrastructure.transaction;

import com.workflowplatform.core.processinstance.application.port.in.TerminateProcessInstanceUseCase;
import com.workflowplatform.core.processinstance.application.command.TerminateProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalTerminateProcessInstanceUseCase implements TerminateProcessInstanceUseCase { private final TerminateProcessInstanceUseCase delegate; public TransactionalTerminateProcessInstanceUseCase(TerminateProcessInstanceUseCase delegate){this.delegate=delegate;} @Transactional public ProcessInstanceView execute(TerminateProcessInstanceCommand input){return delegate.execute(input);} }

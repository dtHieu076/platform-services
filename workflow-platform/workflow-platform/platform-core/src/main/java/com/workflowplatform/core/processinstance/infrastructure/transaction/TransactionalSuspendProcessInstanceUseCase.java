package com.workflowplatform.core.processinstance.infrastructure.transaction;

import com.workflowplatform.core.processinstance.application.port.in.SuspendProcessInstanceUseCase;
import com.workflowplatform.core.processinstance.application.command.SuspendProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalSuspendProcessInstanceUseCase implements SuspendProcessInstanceUseCase { private final SuspendProcessInstanceUseCase delegate; public TransactionalSuspendProcessInstanceUseCase(SuspendProcessInstanceUseCase delegate){this.delegate=delegate;} @Transactional public ProcessInstanceView execute(SuspendProcessInstanceCommand input){return delegate.execute(input);} }

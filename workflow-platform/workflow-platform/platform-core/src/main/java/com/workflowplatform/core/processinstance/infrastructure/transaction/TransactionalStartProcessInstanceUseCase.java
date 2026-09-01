package com.workflowplatform.core.processinstance.infrastructure.transaction;

import com.workflowplatform.core.processinstance.application.port.in.StartProcessInstanceUseCase;
import com.workflowplatform.core.processinstance.application.command.StartProcessInstanceCommand;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalStartProcessInstanceUseCase implements StartProcessInstanceUseCase { private final StartProcessInstanceUseCase delegate; public TransactionalStartProcessInstanceUseCase(StartProcessInstanceUseCase delegate){this.delegate=delegate;} @Transactional public ProcessInstanceView execute(StartProcessInstanceCommand input){return delegate.execute(input);} }

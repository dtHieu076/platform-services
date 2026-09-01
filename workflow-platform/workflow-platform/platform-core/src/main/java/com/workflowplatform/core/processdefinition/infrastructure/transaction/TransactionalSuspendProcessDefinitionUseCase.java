package com.workflowplatform.core.processdefinition.infrastructure.transaction;

import com.workflowplatform.core.processdefinition.application.command.SuspendProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.port.in.SuspendProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalSuspendProcessDefinitionUseCase implements SuspendProcessDefinitionUseCase {

    private final SuspendProcessDefinitionUseCase delegate;

    public TransactionalSuspendProcessDefinitionUseCase(SuspendProcessDefinitionUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public ProcessDefinitionDetailView execute(SuspendProcessDefinitionCommand input) {
        return delegate.execute(input);
    }
}
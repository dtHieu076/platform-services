package com.workflowplatform.core.processdefinition.infrastructure.transaction;

import com.workflowplatform.core.processdefinition.application.command.ActivateProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.port.in.ActivateProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalActivateProcessDefinitionUseCase implements ActivateProcessDefinitionUseCase {

    private final ActivateProcessDefinitionUseCase delegate;

    public TransactionalActivateProcessDefinitionUseCase(ActivateProcessDefinitionUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public ProcessDefinitionDetailView execute(ActivateProcessDefinitionCommand input) {
        return delegate.execute(input);
    }
}
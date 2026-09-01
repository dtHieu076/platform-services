package com.workflowplatform.core.processdefinition.infrastructure.transaction;

import com.workflowplatform.core.processdefinition.application.command.UnarchiveProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.port.in.UnarchiveProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalUnarchiveProcessDefinitionUseCase implements UnarchiveProcessDefinitionUseCase {

    private final UnarchiveProcessDefinitionUseCase delegate;

    public TransactionalUnarchiveProcessDefinitionUseCase(UnarchiveProcessDefinitionUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public ProcessDefinitionDetailView execute(UnarchiveProcessDefinitionCommand input) {
        return delegate.execute(input);
    }
}
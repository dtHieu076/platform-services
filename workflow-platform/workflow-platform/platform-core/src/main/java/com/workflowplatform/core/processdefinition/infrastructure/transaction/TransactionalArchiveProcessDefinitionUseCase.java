package com.workflowplatform.core.processdefinition.infrastructure.transaction;

import com.workflowplatform.core.processdefinition.application.command.ArchiveProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.port.in.ArchiveProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalArchiveProcessDefinitionUseCase implements ArchiveProcessDefinitionUseCase {

    private final ArchiveProcessDefinitionUseCase delegate;

    public TransactionalArchiveProcessDefinitionUseCase(ArchiveProcessDefinitionUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public ProcessDefinitionDetailView execute(ArchiveProcessDefinitionCommand input) {
        return delegate.execute(input);
    }
}
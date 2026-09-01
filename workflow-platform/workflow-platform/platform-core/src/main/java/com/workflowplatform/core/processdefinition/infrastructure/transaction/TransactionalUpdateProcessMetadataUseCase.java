package com.workflowplatform.core.processdefinition.infrastructure.transaction;

import com.workflowplatform.core.processdefinition.application.port.in.UpdateProcessMetadataUseCase;
import com.workflowplatform.core.processdefinition.application.command.UpdateProcessMetadataCommand;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalUpdateProcessMetadataUseCase implements UpdateProcessMetadataUseCase {
    private final UpdateProcessMetadataUseCase delegate;
    public TransactionalUpdateProcessMetadataUseCase(UpdateProcessMetadataUseCase delegate) { this.delegate = delegate; }
    @Transactional public ProcessDefinitionDetailView execute(UpdateProcessMetadataCommand input) { return delegate.execute(input); }
}

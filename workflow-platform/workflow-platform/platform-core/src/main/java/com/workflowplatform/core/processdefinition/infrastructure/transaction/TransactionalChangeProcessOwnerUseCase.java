package com.workflowplatform.core.processdefinition.infrastructure.transaction;

import com.workflowplatform.core.processdefinition.application.port.in.ChangeProcessOwnerUseCase;
import com.workflowplatform.core.processdefinition.application.command.ChangeProcessOwnerCommand;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalChangeProcessOwnerUseCase implements ChangeProcessOwnerUseCase {
    private final ChangeProcessOwnerUseCase delegate;
    public TransactionalChangeProcessOwnerUseCase(ChangeProcessOwnerUseCase delegate) { this.delegate = delegate; }
    @Transactional public ProcessDefinitionDetailView execute(ChangeProcessOwnerCommand input) { return delegate.execute(input); }
}

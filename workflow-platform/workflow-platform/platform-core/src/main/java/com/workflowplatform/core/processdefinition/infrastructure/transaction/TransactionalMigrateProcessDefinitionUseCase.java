package com.workflowplatform.core.processdefinition.infrastructure.transaction;

import com.workflowplatform.core.processdefinition.application.port.in.MigrateProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.command.MigrateProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.view.MigrationRequestView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalMigrateProcessDefinitionUseCase implements MigrateProcessDefinitionUseCase {
    private final MigrateProcessDefinitionUseCase delegate;
    public TransactionalMigrateProcessDefinitionUseCase(MigrateProcessDefinitionUseCase delegate) { this.delegate = delegate; }
    @Transactional public MigrationRequestView execute(MigrateProcessDefinitionCommand input) { return delegate.execute(input); }
}

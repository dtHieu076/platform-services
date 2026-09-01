package com.workflowplatform.core.systemconfig.infrastructure.transaction;

import com.workflowplatform.core.systemconfig.application.command.SaveGlobalConfigGroupCommand;
import com.workflowplatform.core.systemconfig.application.port.in.GlobalSystemConfigUseCase;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalGlobalSystemConfigUseCase implements GlobalSystemConfigUseCase {
    private final GlobalSystemConfigUseCase delegate;
    public TransactionalGlobalSystemConfigUseCase(GlobalSystemConfigUseCase delegate) { this.delegate = delegate; }
    @Transactional
    public void saveGroup(SaveGlobalConfigGroupCommand command) { delegate.saveGroup(command); }
    @Transactional(readOnly = true)
    public Optional<String> getValue(String configKey) { return delegate.getValue(configKey); }
}

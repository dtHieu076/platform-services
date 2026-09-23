package com.workflowplatform.core.processdefinition.infrastructure.transaction;

import com.workflowplatform.core.processdefinition.application.command.DeployProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.port.in.DeployProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transactional Decorator: Äáº£m báº£o tÃ­nh nguyÃªn tá»­ cho toÃ n bá»™ giao dá»‹ch triá»ƒn khai vÃ  lÆ°u trá»¯ dá»¯ liá»‡u.
 */
public class TransactionalDeployProcessDefinitionUseCase implements DeployProcessDefinitionUseCase {

    private final DeployProcessDefinitionUseCase delegate;

    public TransactionalDeployProcessDefinitionUseCase(DeployProcessDefinitionUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public ProcessDefinitionDetailView execute(DeployProcessDefinitionCommand input) {
        return delegate.execute(input);
    }
}
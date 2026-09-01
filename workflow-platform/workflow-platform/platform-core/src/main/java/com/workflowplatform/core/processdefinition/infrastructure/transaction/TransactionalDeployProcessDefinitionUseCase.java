package com.workflowplatform.core.processdefinition.infrastructure.transaction;

import com.workflowplatform.core.processdefinition.application.command.DeployProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.port.in.DeployProcessDefinitionUseCase;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import org.springframework.transaction.annotation.Transactional;

/**
 * Transactional Decorator: Đảm bảo tính nguyên tử cho toàn bộ giao dịch triển khai và lưu trữ dữ liệu.
 */
public final class TransactionalDeployProcessDefinitionUseCase implements DeployProcessDefinitionUseCase {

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
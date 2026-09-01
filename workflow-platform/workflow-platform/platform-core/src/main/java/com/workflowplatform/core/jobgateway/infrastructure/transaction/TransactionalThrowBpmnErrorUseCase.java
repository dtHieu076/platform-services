package com.workflowplatform.core.jobgateway.infrastructure.transaction;

import com.workflowplatform.core.jobgateway.application.command.ThrowBpmnErrorCommand;
import com.workflowplatform.core.jobgateway.application.port.in.ThrowBpmnErrorUseCase;
import com.workflowplatform.core.jobgateway.application.view.ThrowBpmnErrorView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalThrowBpmnErrorUseCase implements ThrowBpmnErrorUseCase {
    private final ThrowBpmnErrorUseCase delegate;
    public TransactionalThrowBpmnErrorUseCase(ThrowBpmnErrorUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public ThrowBpmnErrorView execute(ThrowBpmnErrorCommand command) { return delegate.execute(command); }
}

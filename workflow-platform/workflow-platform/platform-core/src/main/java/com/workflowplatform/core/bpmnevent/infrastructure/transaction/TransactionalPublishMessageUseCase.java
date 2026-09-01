package com.workflowplatform.core.bpmnevent.infrastructure.transaction;

import com.workflowplatform.core.bpmnevent.application.command.PublishMessageCommand;
import com.workflowplatform.core.bpmnevent.application.port.in.PublishMessageUseCase;
import com.workflowplatform.core.bpmnevent.application.view.PublishMessageView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalPublishMessageUseCase implements PublishMessageUseCase {
    private final PublishMessageUseCase delegate;

    public TransactionalPublishMessageUseCase(PublishMessageUseCase delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional
    public PublishMessageView execute(PublishMessageCommand command) {
        return delegate.execute(command);
    }
}

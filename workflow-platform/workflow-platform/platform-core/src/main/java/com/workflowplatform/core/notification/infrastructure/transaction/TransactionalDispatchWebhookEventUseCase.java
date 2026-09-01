package com.workflowplatform.core.notification.infrastructure.transaction;

import com.workflowplatform.core.notification.application.command.DispatchWebhookEventCommand;
import com.workflowplatform.core.notification.application.port.in.DispatchWebhookEventUseCase;
import com.workflowplatform.core.notification.application.view.*;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalDispatchWebhookEventUseCase implements DispatchWebhookEventUseCase {
    private final DispatchWebhookEventUseCase delegate;
    public TransactionalDispatchWebhookEventUseCase(DispatchWebhookEventUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public Void execute(DispatchWebhookEventCommand command) { return delegate.execute(command); }
}

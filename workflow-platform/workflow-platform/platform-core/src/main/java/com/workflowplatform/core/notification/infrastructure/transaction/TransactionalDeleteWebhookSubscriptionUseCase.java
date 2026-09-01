package com.workflowplatform.core.notification.infrastructure.transaction;

import com.workflowplatform.core.notification.application.command.DeleteWebhookSubscriptionCommand;
import com.workflowplatform.core.notification.application.port.in.DeleteWebhookSubscriptionUseCase;
import com.workflowplatform.core.notification.application.view.*;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalDeleteWebhookSubscriptionUseCase implements DeleteWebhookSubscriptionUseCase {
    private final DeleteWebhookSubscriptionUseCase delegate;
    public TransactionalDeleteWebhookSubscriptionUseCase(DeleteWebhookSubscriptionUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public Void execute(DeleteWebhookSubscriptionCommand command) { return delegate.execute(command); }
}

package com.workflowplatform.core.notification.infrastructure.transaction;

import com.workflowplatform.core.notification.application.command.CreateWebhookSubscriptionCommand;
import com.workflowplatform.core.notification.application.port.in.CreateWebhookSubscriptionUseCase;
import com.workflowplatform.core.notification.application.view.*;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalCreateWebhookSubscriptionUseCase implements CreateWebhookSubscriptionUseCase {
    private final CreateWebhookSubscriptionUseCase delegate;
    public TransactionalCreateWebhookSubscriptionUseCase(CreateWebhookSubscriptionUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional
    public WebhookSubscriptionView execute(CreateWebhookSubscriptionCommand command) { return delegate.execute(command); }
}

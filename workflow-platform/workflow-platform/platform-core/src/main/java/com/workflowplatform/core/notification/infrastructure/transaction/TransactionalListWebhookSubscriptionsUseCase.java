package com.workflowplatform.core.notification.infrastructure.transaction;

import com.workflowplatform.core.notification.application.port.in.ListWebhookSubscriptionsUseCase;
import com.workflowplatform.core.notification.application.query.ListWebhookSubscriptionsQuery;
import com.workflowplatform.core.notification.application.view.WebhookSubscriptionPageView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalListWebhookSubscriptionsUseCase implements ListWebhookSubscriptionsUseCase {
    private final ListWebhookSubscriptionsUseCase delegate;
    public TransactionalListWebhookSubscriptionsUseCase(ListWebhookSubscriptionsUseCase delegate) { this.delegate = delegate; }
    @Override @Transactional(readOnly = true)
    public WebhookSubscriptionPageView execute(ListWebhookSubscriptionsQuery query) { return delegate.execute(query); }
}

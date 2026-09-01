package com.workflowplatform.core.notification.application.usecase;

import com.workflowplatform.core.notification.application.port.in.ListWebhookSubscriptionsUseCase;
import com.workflowplatform.core.notification.application.port.out.WebhookSubscriptionRepositoryPort;
import com.workflowplatform.core.notification.application.query.ListWebhookSubscriptionsQuery;
import com.workflowplatform.core.notification.application.view.WebhookSubscriptionPageView;

public final class ListWebhookSubscriptionsHandler implements ListWebhookSubscriptionsUseCase {
    private final WebhookSubscriptionRepositoryPort repository;

    public ListWebhookSubscriptionsHandler(WebhookSubscriptionRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public WebhookSubscriptionPageView execute(ListWebhookSubscriptionsQuery query) {
        return repository.list(query);
    }
}

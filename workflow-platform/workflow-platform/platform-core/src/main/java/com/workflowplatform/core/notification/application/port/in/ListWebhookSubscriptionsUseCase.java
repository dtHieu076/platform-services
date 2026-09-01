package com.workflowplatform.core.notification.application.port.in;

import com.workflowplatform.core.notification.application.query.ListWebhookSubscriptionsQuery;
import com.workflowplatform.core.notification.application.view.WebhookSubscriptionPageView;

public interface ListWebhookSubscriptionsUseCase {
    WebhookSubscriptionPageView execute(ListWebhookSubscriptionsQuery query);
}

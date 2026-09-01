package com.workflowplatform.core.notification.application.port.out;

import com.workflowplatform.core.notification.application.query.ListWebhookDeliveryLogsQuery;
import com.workflowplatform.core.notification.application.view.WebhookDeliveryLogPageView;
import com.workflowplatform.core.notification.domain.model.WebhookDeliveryLog;

public interface WebhookDeliveryLogRepositoryPort {
    WebhookDeliveryLog save(WebhookDeliveryLog log);
    WebhookDeliveryLogPageView list(ListWebhookDeliveryLogsQuery query);
}

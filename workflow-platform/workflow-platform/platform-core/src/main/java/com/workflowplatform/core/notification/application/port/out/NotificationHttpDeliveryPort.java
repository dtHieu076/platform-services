package com.workflowplatform.core.notification.application.port.out;

import com.workflowplatform.core.notification.domain.model.WebhookDeliveryAttempt;

public interface NotificationHttpDeliveryPort {
    boolean deliver(WebhookDeliveryAttempt attempt, String signature);
}

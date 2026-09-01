package com.workflowplatform.core.notification.application.port.out;

import com.workflowplatform.core.notification.domain.model.AlertNotification;

public interface AlertNotificationRepositoryPort {
    AlertNotification save(AlertNotification notification);
}

package com.workflowplatform.core.notification.application.mapper;

import com.workflowplatform.core.notification.application.view.AlertNotificationView;
import com.workflowplatform.core.notification.domain.model.AlertNotification;

public final class AlertNotificationViewMapper {
    public AlertNotificationView toView(AlertNotification notification) {
        return new AlertNotificationView(notification.id(), notification.alertRuleId().value(), notification.payload().value(), notification.triggeredAt());
    }
}

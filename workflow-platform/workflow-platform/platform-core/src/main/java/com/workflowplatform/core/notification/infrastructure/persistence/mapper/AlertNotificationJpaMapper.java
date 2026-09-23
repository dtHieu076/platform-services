package com.workflowplatform.core.notification.infrastructure.persistence.mapper;

import com.workflowplatform.core.notification.domain.model.AlertNotification;
import com.workflowplatform.core.notification.domain.valueobject.AlertRuleId;
import com.workflowplatform.core.notification.domain.valueobject.NotificationPayload;
import com.workflowplatform.core.notification.infrastructure.persistence.entity.AlertNotificationJpaEntity;

public final class AlertNotificationJpaMapper {

    public AlertNotificationJpaEntity toEntity(AlertNotification domain) {
        AlertNotificationJpaEntity entity = new AlertNotificationJpaEntity();
        entity.id = domain.id();
        entity.environmentId = domain.environmentId();
        entity.alertRuleId = domain.alertRuleId().value();
        entity.payload = domain.payload().value();
        entity.triggeredAt = domain.triggeredAt();
        return entity;
    }

    public AlertNotification toDomain(AlertNotificationJpaEntity entity) {
        return new AlertNotification(
                entity.id,
                entity.environmentId,
                AlertRuleId.of(entity.alertRuleId),
                NotificationPayload.of(entity.payload),
                entity.triggeredAt
        );
    }
}

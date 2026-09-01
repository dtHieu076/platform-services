package com.workflowplatform.core.notification.infrastructure.persistence.mapper;

import com.workflowplatform.core.notification.domain.model.AlertNotification;
import com.workflowplatform.core.notification.domain.valueobject.AlertRuleId;
import com.workflowplatform.core.notification.domain.valueobject.NotificationPayload;
import com.workflowplatform.core.notification.infrastructure.persistence.entity.AlertNotificationJpaEntity;
import java.util.Map;

public final class AlertNotificationJpaMapper {
    public AlertNotificationJpaEntity toEntity(AlertNotification d) { var e = new AlertNotificationJpaEntity(); e.id=d.id(); e.environmentId=d.environmentId(); e.alertRuleId=d.alertRuleId().value(); e.payloadJson=d.payload().value().toString(); e.triggeredAt=d.triggeredAt(); return e; }
    public AlertNotification toDomain(AlertNotificationJpaEntity e) { return new AlertNotification(e.id, e.environmentId, AlertRuleId.of(e.alertRuleId), NotificationPayload.of(Map.of()), e.triggeredAt); }
}

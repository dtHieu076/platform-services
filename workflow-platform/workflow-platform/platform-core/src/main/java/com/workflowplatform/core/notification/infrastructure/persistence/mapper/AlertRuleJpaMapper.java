package com.workflowplatform.core.notification.infrastructure.persistence.mapper;

import com.workflowplatform.core.notification.domain.model.AlertRule;
import com.workflowplatform.core.notification.domain.valueobject.*;
import com.workflowplatform.core.notification.infrastructure.persistence.entity.AlertRuleJpaEntity;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public final class AlertRuleJpaMapper {
  public AlertRuleJpaEntity toEntity(AlertRule d) {
    var e = new AlertRuleJpaEntity();
    e.id = d.id().value();
    e.environmentId = d.environmentId();
    e.name = d.name();
    e.metricType = d.metricType().value();
    e.comparisonOperator = d.comparisonOperator().value();
    e.thresholdValue = d.threshold().value();
    e.windowMinutes = d.window().minutes();
    e.ownerTeamId = d.ownerTeamId();
    e.notificationChannelId =
        d.notificationChannelId() == null ? null : d.notificationChannelId().value();
    e.enabled = d.enabled();
    e.createdBy = d.createdBy();
    e.createdAt = d.createdAt();
    e.updatedAt = d.updatedAt();
    return e;
  }

  public AlertRule toDomain(AlertRuleJpaEntity e) {
    return new AlertRule(
        AlertRuleId.of(e.id),
        e.environmentId,
        e.name,
        AlertMetricType.of(e.metricType),
        AlertComparisonOperator.of(e.comparisonOperator),
        AlertThreshold.of(e.thresholdValue),
        AlertWindow.of(e.windowMinutes),
        e.ownerTeamId,
        e.notificationChannelId == null ? null : NotificationChannelId.of(e.notificationChannelId),
        Map.of(),
        Boolean.TRUE.equals(e.enabled),
        e.createdBy,
        e.createdAt,
        e.updatedAt);
  }
}

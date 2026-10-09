package com.workflowplatform.core.notification.application.mapper;

import com.workflowplatform.core.notification.application.view.AlertRuleView;
import com.workflowplatform.core.notification.domain.model.AlertRule;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public final class AlertRuleViewMapper {
  public AlertRuleView toView(AlertRule rule) {
    return new AlertRuleView(
        rule.id().value(),
        rule.name(),
        rule.metricType().value(),
        rule.comparisonOperator().value(),
        rule.threshold().value().doubleValue(),
        rule.window().minutes(),
        rule.notificationChannelId() == null
            ? List.of()
            : List.of(rule.notificationChannelId().value()),
        rule.enabled(),
        rule.createdAt());
  }
}

package com.workflowplatform.core.notification.domain.policy;

import com.workflowplatform.core.notification.domain.model.AlertRule;
import org.springframework.stereotype.Component;

@Component
public final class AlertRulePolicy {
  public void validate(AlertRule rule) {
    if (rule == null
        || rule.environmentId() == null
        || rule.name() == null
        || rule.name().isBlank()) {
      throw new IllegalArgumentException("alert rule requires environment and name");
    }
  }
}

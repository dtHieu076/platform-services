package com.workflowplatform.core.notification.domain.policy;

import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class NotificationScopePolicy {
  public void requireEnvironment(UUID environmentId) {
    if (environmentId == null) {
      throw new IllegalArgumentException("environmentId is required");
    }
  }
}

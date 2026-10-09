package com.workflowplatform.core.notification.domain.policy;

import com.workflowplatform.core.notification.domain.model.NotificationChannel;
import org.springframework.stereotype.Component;

@Component
public final class NotificationChannelPolicy {
  public void validate(NotificationChannel channel) {
    if (channel == null
        || channel.environmentId() == null
        || channel.name() == null
        || channel.name().isBlank()) {
      throw new IllegalArgumentException("notification channel requires environment and name");
    }
  }
}

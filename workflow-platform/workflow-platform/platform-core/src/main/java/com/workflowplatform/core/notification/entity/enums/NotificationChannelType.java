package com.workflowplatform.core.notification.entity.enums;

import java.util.Locale;
import java.util.Set;

public enum NotificationChannelType {
  EMAIL,
  SLACK,
  WEBHOOK;

  private static final Set<String> ALLOWED = Set.of("email", "slack", "webhook");

  public String dbValue() {
    return name().toLowerCase(Locale.ROOT);
  }

  public static NotificationChannelType from(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("CHANNEL_TYPE_REQUIRED");
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (!ALLOWED.contains(normalized)) {
      throw new IllegalArgumentException("INVALID_CHANNEL_TYPE");
    }
    return valueOf(normalized.toUpperCase(Locale.ROOT));
  }
}

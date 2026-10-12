package com.workflowplatform.core.topic.entity.enums;

import java.util.Locale;
import java.util.Set;

public enum TopicStatus {
  ACTIVE("active"),
  INACTIVE("inactive"),
  DISABLED("disabled"),
  ARCHIVED("archived");

  private final String dbValue;

  private static final Set<String> ALLOWED = Set.of("active", "inactive", "disabled", "archived");

  TopicStatus(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public boolean isActive() {
    return this == ACTIVE;
  }

  public static TopicStatus from(String value) {
    if (value == null || value.isBlank()) {
      return ACTIVE;
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (!ALLOWED.contains(normalized)) {
      throw new IllegalArgumentException("TOPIC_STATUS_UNKNOWN");
    }
    for (TopicStatus status : values()) {
      if (status.dbValue.equals(normalized)) {
        return status;
      }
    }
    throw new IllegalArgumentException("TOPIC_STATUS_UNKNOWN");
  }
}

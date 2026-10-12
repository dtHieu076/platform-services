package com.workflowplatform.core.processdefinition.entity.enums;

import java.util.Locale;

public enum ProcessDefinitionStatus {
  ACTIVE,
  SUSPENDED,
  ARCHIVED;

  public String dbValue() {
    return name().toLowerCase(Locale.ROOT);
  }

  public boolean isActive() {
    return this == ACTIVE;
  }

  public boolean isSuspended() {
    return this == SUSPENDED;
  }

  public boolean isArchived() {
    return this == ARCHIVED;
  }

  public static ProcessDefinitionStatus from(String dbValue) {
    if (dbValue == null || dbValue.isBlank()) {
      return ACTIVE;
    }
    return valueOf(dbValue.trim().toUpperCase(Locale.ROOT));
  }
}

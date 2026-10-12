package com.workflowplatform.core.processinstance.entity.enums;

import java.util.Locale;

public enum StartedByType {
  USER,
  SERVICE,
  SYSTEM;

  public String dbValue() {
    return name().toLowerCase(Locale.ROOT);
  }

  public static StartedByType from(String dbValue) {
    if (dbValue == null || dbValue.isBlank()) {
      return SYSTEM;
    }
    return valueOf(dbValue.trim().toUpperCase(Locale.ROOT));
  }
}

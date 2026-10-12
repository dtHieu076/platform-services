package com.workflowplatform.core.integration.entity.enums;

import java.util.Locale;

public enum ServiceStatus {
  INACTIVE,
  ACTIVE,
  SUSPENDED,
  DELETED;

  public String dbValue() {
    return name().toLowerCase(Locale.ROOT);
  }

  public static ServiceStatus from(String value) {
    if (value == null || value.isBlank()) {
      return INACTIVE;
    }
    return valueOf(value.trim().toUpperCase(Locale.ROOT));
  }
}

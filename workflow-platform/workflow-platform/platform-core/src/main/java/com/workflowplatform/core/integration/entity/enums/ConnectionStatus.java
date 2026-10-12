package com.workflowplatform.core.integration.entity.enums;

import java.util.Locale;

public enum ConnectionStatus {
  ONLINE,
  OFFLINE;

  public String dbValue() {
    return name().toLowerCase(Locale.ROOT);
  }

  public static ConnectionStatus from(String value) {
    if (value == null || value.isBlank()) {
      return OFFLINE;
    }
    return valueOf(value.trim().toUpperCase(Locale.ROOT));
  }
}

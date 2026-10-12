package com.workflowplatform.core.processdefinition.entity.enums;

import java.util.Locale;

public enum DeploySource {
  MANUAL,
  CICD;

  public String dbValue() {
    return name().toLowerCase(Locale.ROOT);
  }

  public static DeploySource from(String value) {
    if (value == null || value.isBlank()) {
      return MANUAL;
    }
    return valueOf(value.trim().toUpperCase(Locale.ROOT));
  }
}

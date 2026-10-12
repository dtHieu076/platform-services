package com.workflowplatform.core.processdefinition.entity.enums;

import java.util.Locale;

public enum MigrationPolicy {
  KEEP_OLD,
  MIGRATE;

  public String dbValue() {
    return name().toLowerCase(Locale.ROOT);
  }

  public static MigrationPolicy from(String value) {
    if (value == null || value.isBlank()) {
      return KEEP_OLD;
    }
    return valueOf(value.trim().toUpperCase(Locale.ROOT));
  }
}

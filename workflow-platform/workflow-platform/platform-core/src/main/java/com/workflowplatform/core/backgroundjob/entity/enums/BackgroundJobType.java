package com.workflowplatform.core.backgroundjob.entity.enums;

import java.util.Locale;

public enum BackgroundJobType {
  BULK_RETRY("bulk_retry"),
  BULK_TERMINATE("bulk_terminate"),
  INSTANCE_MIGRATE("instance_migrate"),
  REPORT_EXPORT("report_export"),
  CONFIG_RESTORE("config_restore");

  private final String dbValue;

  BackgroundJobType(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public static BackgroundJobType from(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("Background job type is required");
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    for (BackgroundJobType type : values()) {
      if (type.dbValue.equals(normalized)) {
        return type;
      }
    }
    throw new IllegalArgumentException("Unknown background job type: " + value);
  }
}

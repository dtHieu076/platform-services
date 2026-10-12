package com.workflowplatform.core.backgroundjob.entity.enums;

import java.util.Locale;

public enum BackgroundJobItemStatus {
  PENDING("pending"),
  SUCCESS("success"),
  FAILED("failed");

  private final String dbValue;

  BackgroundJobItemStatus(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public static BackgroundJobItemStatus from(String value) {
    if (value == null || value.isBlank()) {
      return PENDING;
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    for (BackgroundJobItemStatus status : values()) {
      if (status.dbValue.equals(normalized)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown background job item status: " + value);
  }
}

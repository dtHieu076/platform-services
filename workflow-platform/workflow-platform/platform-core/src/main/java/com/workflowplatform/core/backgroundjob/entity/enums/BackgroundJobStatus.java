package com.workflowplatform.core.backgroundjob.entity.enums;

import java.util.Locale;

public enum BackgroundJobStatus {
  QUEUED,
  RUNNING,
  COMPLETED,
  FAILED,
  CANCELLED;

  public String dbValue() {
    return name().toLowerCase(Locale.ROOT);
  }

  public boolean isTerminal() {
    return this == COMPLETED || this == FAILED || this == CANCELLED;
  }

  public static BackgroundJobStatus from(String dbValue) {
    if (dbValue == null || dbValue.isBlank()) {
      throw new IllegalArgumentException("Background job status is required");
    }
    return valueOf(dbValue.trim().toUpperCase(Locale.ROOT));
  }
}

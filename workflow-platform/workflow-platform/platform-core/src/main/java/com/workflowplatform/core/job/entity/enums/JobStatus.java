package com.workflowplatform.core.job.entity.enums;

import java.util.Locale;
import java.util.Set;

public enum JobStatus {
  PENDING("pending"),
  LOCKED("locked"),
  COMPLETED("completed"),
  FAILED("failed"),
  INCIDENT("incident"),
  CANCELLED("cancelled");

  private final String dbValue;

  private static final Set<String> KNOWN_VALUES =
      Set.of("pending", "locked", "completed", "failed", "incident", "cancelled");

  JobStatus(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public static JobStatus from(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("JOB_STATUS_REQUIRED");
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (!KNOWN_VALUES.contains(normalized)) {
      throw new IllegalArgumentException("JOB_STATUS_UNKNOWN");
    }
    for (JobStatus status : values()) {
      if (status.dbValue.equals(normalized)) {
        return status;
      }
    }
    throw new IllegalArgumentException("JOB_STATUS_UNKNOWN");
  }
}

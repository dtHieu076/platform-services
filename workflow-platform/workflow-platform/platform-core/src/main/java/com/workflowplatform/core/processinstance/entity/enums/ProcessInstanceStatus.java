package com.workflowplatform.core.processinstance.entity.enums;

public enum ProcessInstanceStatus {
  PLACEHOLDER("placeholder"),
  RUNNING("running"),
  SUSPENDED("suspended"),
  COMPLETED("completed"),
  TERMINATED("terminated"),
  INCIDENT("incident");

  private final String dbValue;

  ProcessInstanceStatus(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public boolean isEnded() {
    return this == COMPLETED || this == TERMINATED;
  }

  public boolean isSuspended() {
    return this == SUSPENDED;
  }

  public boolean isPlaceholder() {
    return this == PLACEHOLDER;
  }

  public static ProcessInstanceStatus from(String dbValue) {
    if (dbValue == null || dbValue.isBlank()) {
      return RUNNING;
    }
    for (ProcessInstanceStatus status : values()) {
      if (status.dbValue.equalsIgnoreCase(dbValue.trim())) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown process instance status: " + dbValue);
  }
}

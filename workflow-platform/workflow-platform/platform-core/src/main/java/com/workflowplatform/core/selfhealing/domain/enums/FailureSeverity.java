package com.workflowplatform.core.selfhealing.domain.enums;

public enum FailureSeverity {
  LOW,
  MEDIUM,
  HIGH,
  CRITICAL;

  public boolean atLeast(FailureSeverity other) {
    return this.ordinal() >= other.ordinal();
  }
}

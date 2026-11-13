package com.workflowplatform.core.selfhealing.domain.bpmn.enums;

public enum AntiPatternSeverity {
  LOW,
  MEDIUM,
  HIGH,
  CRITICAL;

  public boolean atLeast(AntiPatternSeverity other) {
    return this.ordinal() >= other.ordinal();
  }
}

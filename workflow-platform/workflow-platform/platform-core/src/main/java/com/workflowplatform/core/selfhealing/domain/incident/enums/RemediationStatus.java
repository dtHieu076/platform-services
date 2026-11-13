package com.workflowplatform.core.selfhealing.domain.incident.enums;

public enum RemediationStatus {
  PENDING,
  AWAITING_APPROVAL,
  EXECUTING,
  SUCCEEDED,
  VERIFYING,
  FAILED,
  VERIFIED,
  VERIFICATION_FAILED,
  ESCALATED;

  public boolean isTerminal() {
    return this == SUCCEEDED
        || this == FAILED
        || this == VERIFIED
        || this == VERIFICATION_FAILED
        || this == ESCALATED;
  }

  public boolean isActive() {
    return this == PENDING || this == AWAITING_APPROVAL || this == EXECUTING || this == VERIFYING;
  }
}

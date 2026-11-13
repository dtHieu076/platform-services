package com.workflowplatform.core.selfhealing.domain.bpmn.enums;

public enum FindingReviewStatus {
  OPEN,
  ACCEPTED,
  DISMISSED;

  public boolean isOpen() {
    return this == OPEN;
  }
}

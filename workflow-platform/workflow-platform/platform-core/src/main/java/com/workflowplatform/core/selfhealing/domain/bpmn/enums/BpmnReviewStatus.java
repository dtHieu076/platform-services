package com.workflowplatform.core.selfhealing.domain.bpmn.enums;

public enum BpmnReviewStatus {
  PENDING,
  RUNNING,
  COMPLETED,
  FAILED;

  public boolean isTerminal() {
    return this == COMPLETED || this == FAILED;
  }

  public boolean isActive() {
    return this == PENDING || this == RUNNING;
  }
}

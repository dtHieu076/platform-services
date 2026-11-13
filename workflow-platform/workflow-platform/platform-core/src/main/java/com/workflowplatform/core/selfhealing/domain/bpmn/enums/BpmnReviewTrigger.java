package com.workflowplatform.core.selfhealing.domain.bpmn.enums;

public enum BpmnReviewTrigger {
  AUTO_DEPLOY,
  MANUAL,
  VALIDATE_FAILED,
  DEPLOY_FAILED,
  SYNTAX_ERROR,
  VALIDATE_WARNING;

  public boolean isErrorFix() {
    return this == VALIDATE_FAILED || this == DEPLOY_FAILED || this == SYNTAX_ERROR;
  }

  public boolean hasLlmContext() {
    return isErrorFix() || this == VALIDATE_WARNING;
  }
}

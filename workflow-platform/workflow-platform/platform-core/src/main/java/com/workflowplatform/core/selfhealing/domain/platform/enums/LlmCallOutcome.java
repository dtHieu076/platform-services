package com.workflowplatform.core.selfhealing.domain.platform.enums;

public enum LlmCallOutcome {
  SUCCESS,
  SCHEMA_INVALID,
  EVIDENCE_INVALID,
  ACTION_NOT_ALLOWED,
  TIMEOUT,
  BUDGET_EXCEEDED
}

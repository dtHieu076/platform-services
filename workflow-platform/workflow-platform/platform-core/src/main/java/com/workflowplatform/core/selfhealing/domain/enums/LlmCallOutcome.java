package com.workflowplatform.core.selfhealing.domain.enums;

public enum LlmCallOutcome {
  SUCCESS,
  SCHEMA_INVALID,
  EVIDENCE_INVALID,
  ACTION_NOT_ALLOWED,
  TIMEOUT,
  BUDGET_EXCEEDED
}

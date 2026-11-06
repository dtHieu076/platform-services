package com.workflowplatform.core.selfhealing.domain.enums;

public enum RemediationActionType {
  RETRY,
  RESOLVE_WITH_VARIABLE,
  CANCEL_INSTANCE,
  MODIFY_TOKEN,
  CUSTOM_WEBHOOK,
  ESCALATE
}

package com.workflowplatform.core.outboundwebhook.entity.enums;

public enum OutboundWebhookStatus {
  ACTIVE,
  PAUSED,
  AUTO_PAUSED,
  DELETED;

  public boolean deliverable() {
    return this == ACTIVE;
  }
}

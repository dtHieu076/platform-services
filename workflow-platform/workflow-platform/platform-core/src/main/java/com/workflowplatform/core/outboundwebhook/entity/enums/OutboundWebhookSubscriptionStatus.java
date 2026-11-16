package com.workflowplatform.core.outboundwebhook.entity.enums;

public enum OutboundWebhookSubscriptionStatus {
  ACTIVE,
  PAUSED,
  DELETED;

  public boolean active() {
    return this == ACTIVE;
  }
}

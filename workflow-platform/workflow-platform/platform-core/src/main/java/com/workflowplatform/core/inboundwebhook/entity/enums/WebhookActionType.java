package com.workflowplatform.core.inboundwebhook.entity.enums;

import java.util.Locale;

public enum WebhookActionType {
  START_PROCESS("start_process"),
  CORRELATE_MESSAGE("correlate_message"),
  BROADCAST_SIGNAL("broadcast_signal");

  private final String dbValue;

  WebhookActionType(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public static WebhookActionType from(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("Webhook action type is required");
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    for (WebhookActionType type : values()) {
      if (type.dbValue.equals(normalized)) {
        return type;
      }
    }
    throw new IllegalArgumentException("Unknown webhook action type: " + value);
  }
}

package com.workflowplatform.core.inboundwebhook.entity.enums;

import java.util.Locale;

public enum WebhookEventStatus {
  RECEIVED("received"),
  PROCESSED("processed"),
  DUPLICATED("duplicated"),
  REJECTED_SIGNATURE("rejected_signature"),
  REJECTED_IP("rejected_ip"),
  REJECTED_RATE_LIMIT("rejected_rate_limit"),
  REJECTED_DISABLED("rejected_disabled"),
  PROCESSING_FAILED("processing_failed");

  private final String dbValue;

  WebhookEventStatus(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public boolean isTerminal() {
    return this != RECEIVED;
  }

  public static WebhookEventStatus from(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("Webhook event status is required");
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    for (WebhookEventStatus status : values()) {
      if (status.dbValue.equals(normalized)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown webhook event status: " + value);
  }
}

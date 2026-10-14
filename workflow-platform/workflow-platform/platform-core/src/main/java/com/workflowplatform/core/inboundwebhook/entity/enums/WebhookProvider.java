package com.workflowplatform.core.inboundwebhook.entity.enums;

import java.util.Locale;

public enum WebhookProvider {
  PAYOS("payos"),
  STRIPE("stripe"),
  GENERIC("generic");

  private final String dbValue;

  WebhookProvider(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public static WebhookProvider from(String value) {
    if (value == null || value.isBlank()) {
      return GENERIC;
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    for (WebhookProvider provider : values()) {
      if (provider.dbValue.equals(normalized)) {
        return provider;
      }
    }
    throw new IllegalArgumentException("Unknown webhook provider: " + value);
  }
}

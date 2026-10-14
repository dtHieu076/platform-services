package com.workflowplatform.core.inboundwebhook.entity.enums;

import java.util.Locale;

public enum SignatureAlgorithm {
  HMAC_SHA256("hmac-sha256");

  private final String dbValue;

  SignatureAlgorithm(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public static SignatureAlgorithm from(String value) {
    if (value == null || value.isBlank()) {
      return HMAC_SHA256;
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    for (SignatureAlgorithm algorithm : values()) {
      if (algorithm.dbValue.equals(normalized)) {
        return algorithm;
      }
    }
    throw new IllegalArgumentException("Unknown signature algorithm: " + value);
  }
}

package com.workflowplatform.core.auditlog.entity.enums;

import java.util.Locale;

public enum AuditActorType {
  USER,
  SERVICE,
  SYSTEM;

  public String dbValue() {
    return name();
  }

  public static AuditActorType from(String value) {
    if (value == null || value.isBlank()) {
      return SYSTEM;
    }
    String normalized = value.trim().toUpperCase(Locale.ROOT);
    try {
      return valueOf(normalized);
    } catch (IllegalArgumentException ex) {
      throw new IllegalArgumentException("INVALID_ACTOR_TYPE: " + value);
    }
  }
}

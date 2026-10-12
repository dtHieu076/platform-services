package com.workflowplatform.core.notification.entity.enums;

import java.util.Locale;
import java.util.Set;

public enum AlertComparisonOperator {
  GT("gt"),
  GTE("gte"),
  LT("lt"),
  LTE("lte"),
  EQ("eq"),
  NEQ("neq");

  private final String dbValue;
  private static final Set<String> ALLOWED = Set.of("gt", "gte", "lt", "lte", "eq", "neq");

  AlertComparisonOperator(String dbValue) {
    this.dbValue = dbValue;
  }

  public String dbValue() {
    return dbValue;
  }

  public static AlertComparisonOperator from(String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("ALERT_OPERATOR_REQUIRED");
    }
    String normalized = value.trim().toLowerCase(Locale.ROOT);
    if (!ALLOWED.contains(normalized)) {
      throw new IllegalArgumentException("INVALID_ALERT_OPERATOR");
    }
    for (AlertComparisonOperator op : values()) {
      if (op.dbValue.equals(normalized)) return op;
    }
    throw new IllegalArgumentException("INVALID_ALERT_OPERATOR");
  }
}

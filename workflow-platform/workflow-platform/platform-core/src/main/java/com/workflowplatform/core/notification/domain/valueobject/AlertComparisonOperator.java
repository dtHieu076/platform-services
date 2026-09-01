package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Locale;
import java.util.Set;

public record AlertComparisonOperator(String value) {
    private static final Set<String> ALLOWED = Set.of("GT", "GTE", "LT", "LTE", "EQ", "NEQ");
    public AlertComparisonOperator {
        value = value == null ? null : value.trim().toUpperCase(Locale.ROOT);
        if (value == null || !ALLOWED.contains(value)) {
            throw new IllegalArgumentException("invalid alert comparison operator");
        }
    }
    public static AlertComparisonOperator of(String value) { return new AlertComparisonOperator(value); }
}

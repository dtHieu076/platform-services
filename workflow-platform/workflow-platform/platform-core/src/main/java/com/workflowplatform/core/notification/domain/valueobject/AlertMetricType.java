package com.workflowplatform.core.notification.domain.valueobject;

import java.util.Locale;
import java.util.Objects;

public record AlertMetricType(String value) {
    public AlertMetricType {
        Objects.requireNonNull(value, "metricType");
        value = value.trim().toUpperCase(Locale.ROOT);
        if (value.isBlank() || value.length() > 100) {
            throw new IllegalArgumentException("invalid metricType");
        }
    }
    public static AlertMetricType of(String value) { return new AlertMetricType(value); }
}

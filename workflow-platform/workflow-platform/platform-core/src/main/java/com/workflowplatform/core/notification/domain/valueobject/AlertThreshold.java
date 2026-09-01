package com.workflowplatform.core.notification.domain.valueobject;

import java.math.BigDecimal;
import java.util.Objects;

public record AlertThreshold(BigDecimal value) {
    public AlertThreshold {
        Objects.requireNonNull(value, "thresholdValue");
    }
    public static AlertThreshold of(BigDecimal value) { return new AlertThreshold(value); }
    public static AlertThreshold of(Double value) { return new AlertThreshold(value == null ? null : BigDecimal.valueOf(value)); }
}

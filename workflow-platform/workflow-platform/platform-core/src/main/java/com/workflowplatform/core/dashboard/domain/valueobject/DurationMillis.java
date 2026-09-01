package com.workflowplatform.core.dashboard.domain.valueobject;

import java.math.BigDecimal;

public record DurationMillis(BigDecimal value) {
    public DurationMillis {
        if (value != null && value.signum() < 0) {
            throw new IllegalArgumentException("DURATION_MILLIS_NEGATIVE");
        }
    }
    public static DurationMillis of(BigDecimal value) { return new DurationMillis(value); }
}

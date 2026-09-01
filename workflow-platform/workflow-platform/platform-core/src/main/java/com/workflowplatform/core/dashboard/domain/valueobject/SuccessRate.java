package com.workflowplatform.core.dashboard.domain.valueobject;

import java.math.BigDecimal;

public record SuccessRate(BigDecimal value) {
    public SuccessRate {
        if (value != null && (value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0)) {
            throw new IllegalArgumentException("SUCCESS_RATE_OUT_OF_RANGE");
        }
    }
    public static SuccessRate of(BigDecimal value) { return new SuccessRate(value); }
}

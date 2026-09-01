package com.workflowplatform.core.dashboard.domain.valueobject;

import java.math.BigDecimal;
import java.util.Objects;

public record JobThroughputPerMinute(BigDecimal value) {
    public JobThroughputPerMinute {
        Objects.requireNonNull(value, "jobThroughputPerMinute");
        if (value.signum() < 0) {
            throw new IllegalArgumentException("JOB_THROUGHPUT_NEGATIVE");
        }
    }
    public static JobThroughputPerMinute of(BigDecimal value) { return new JobThroughputPerMinute(value == null ? BigDecimal.ZERO : value); }
}

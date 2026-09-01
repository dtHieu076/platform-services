package com.workflowplatform.core.dashboard.domain.valueobject;

import java.time.Instant;

public record ReportDateRange(Instant from, Instant to) {
    public ReportDateRange {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("REPORT_DATE_RANGE_INVALID");
        }
    }
    public static ReportDateRange of(Instant from, Instant to) { return new ReportDateRange(from, to); }
}

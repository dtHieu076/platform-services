package com.workflowplatform.core.dashboard.domain.valueobject;

public record DashboardMetricCount(long value) {
    public DashboardMetricCount {
        if (value < 0) {
            throw new IllegalArgumentException("DASHBOARD_METRIC_COUNT_NEGATIVE");
        }
    }
    public int intValue() { return Math.toIntExact(value); }
    public static DashboardMetricCount of(long value) { return new DashboardMetricCount(value); }
}

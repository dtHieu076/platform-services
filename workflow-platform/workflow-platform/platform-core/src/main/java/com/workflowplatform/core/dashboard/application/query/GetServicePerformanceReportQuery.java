package com.workflowplatform.core.dashboard.application.query;

import java.time.Instant;

public record GetServicePerformanceReportQuery(String environment, Instant from, Instant to) {
}

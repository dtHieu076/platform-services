package com.workflowplatform.core.dashboard.application.view;

import java.math.BigDecimal;
import java.time.Instant;

public record ReportTrendPointView(Instant bucket, BigDecimal value) {
}

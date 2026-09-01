package com.workflowplatform.core.dashboard.interfaces.rest.response;

import java.math.BigDecimal;
import java.time.Instant;

public record ReportTrendPointResponse(Instant bucket, BigDecimal value) {
}

package com.workflowplatform.core.dashboard.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record ReportTrendPointResponse(Instant bucket, BigDecimal value) {}

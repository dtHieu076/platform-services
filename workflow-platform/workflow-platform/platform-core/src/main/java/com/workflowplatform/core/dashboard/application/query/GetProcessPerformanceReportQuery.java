package com.workflowplatform.core.dashboard.application.query;

import java.time.Instant;
import java.util.UUID;

public record GetProcessPerformanceReportQuery(
    String environment, UUID processDefinitionId, Instant from, Instant to) {}

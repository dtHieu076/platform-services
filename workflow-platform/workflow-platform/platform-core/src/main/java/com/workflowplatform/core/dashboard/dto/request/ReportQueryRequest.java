package com.workflowplatform.core.dashboard.dto.request;

import java.time.Instant;
import java.util.UUID;

/**
 * Query request cho process/service performance report. Process definition là optional — nếu null
 * thì báo cáo tất cả.
 */
public record ReportQueryRequest(Instant from, Instant to, UUID processDefinitionId) {}

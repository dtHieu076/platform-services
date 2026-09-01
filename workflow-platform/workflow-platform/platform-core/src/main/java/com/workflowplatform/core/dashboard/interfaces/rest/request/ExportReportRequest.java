package com.workflowplatform.core.dashboard.interfaces.rest.request;

import java.time.Instant;
import java.util.UUID;

public record ExportReportRequest(String scope, Instant from, Instant to, String format, UUID processDefinitionId) {
}

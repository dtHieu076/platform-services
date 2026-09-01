package com.workflowplatform.core.dashboard.interfaces.rest.response;

import java.util.Map;
import java.util.UUID;

public record ExportReportResponse(UUID backgroundJobId, String status, String downloadUrl, Map<String, Object> metadata) {
}

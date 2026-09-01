package com.workflowplatform.core.dashboard.application.view;

import java.util.Map;
import java.util.UUID;

public record ExportReportView(UUID backgroundJobId, String status, String downloadUrl, Map<String, Object> metadata) {
    public ExportReportView {
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}

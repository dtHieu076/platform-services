package com.workflowplatform.core.incident.integration;

import java.util.UUID;

public interface BackgroundJobPort {
  UUID enqueueBulkRetry(UUID environmentId, String note);
}

package com.workflowplatform.core.incident.integration;

import java.util.UUID;

public interface JobRetryPort {
  void retryJob(UUID jobId, String note);
}

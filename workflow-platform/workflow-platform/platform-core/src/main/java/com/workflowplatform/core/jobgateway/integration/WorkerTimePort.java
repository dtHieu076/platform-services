package com.workflowplatform.core.jobgateway.integration;

import java.time.Instant;

public interface WorkerTimePort {
  Instant now();
}

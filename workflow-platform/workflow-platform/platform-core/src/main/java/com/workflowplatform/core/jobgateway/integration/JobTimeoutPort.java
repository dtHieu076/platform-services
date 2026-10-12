package com.workflowplatform.core.jobgateway.integration;

import java.time.Duration;

public interface JobTimeoutPort {
  boolean updateJobTimeout(long jobKey, Duration newTimeout);
}

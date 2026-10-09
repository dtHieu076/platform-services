package com.workflowplatform.core.jobgateway.application.port.out;

import java.time.Duration;

public interface JobTimeoutPort {
  boolean updateJobTimeout(long jobKey, Duration newTimeout);
}

package com.workflowplatform.core.incident.infrastructure.integration;

import com.workflowplatform.core.incident.application.port.out.JobRetryPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class JobRetryAdapter implements JobRetryPort {
  public void retryJob(UUID jobId, String note) {}
}

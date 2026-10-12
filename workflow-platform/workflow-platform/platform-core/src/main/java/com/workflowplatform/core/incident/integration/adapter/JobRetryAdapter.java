package com.workflowplatform.core.incident.integration.adapter;

import com.workflowplatform.core.incident.integration.JobRetryPort;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class JobRetryAdapter implements JobRetryPort {

  @Override
  public void retryJob(UUID jobId, String note) {
    // Code cũ giữ nguyên — no-op
  }
}

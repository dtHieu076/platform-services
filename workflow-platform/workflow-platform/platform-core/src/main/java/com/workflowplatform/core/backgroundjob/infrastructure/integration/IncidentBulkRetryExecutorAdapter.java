package com.workflowplatform.core.backgroundjob.infrastructure.integration;

import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobWorkerOutcome;
import com.workflowplatform.core.backgroundjob.application.port.out.IncidentBulkRetryExecutorPort;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class IncidentBulkRetryExecutorAdapter implements IncidentBulkRetryExecutorPort {
  public BackgroundJobWorkerOutcome execute(UUID jobId, Map<String, Object> payload) {
    return BackgroundJobWorkerOutcome.empty();
  }
}

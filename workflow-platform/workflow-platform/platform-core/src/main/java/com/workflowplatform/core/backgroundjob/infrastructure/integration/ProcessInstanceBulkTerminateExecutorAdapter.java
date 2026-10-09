package com.workflowplatform.core.backgroundjob.infrastructure.integration;

import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobWorkerOutcome;
import com.workflowplatform.core.backgroundjob.application.port.out.ProcessInstanceBulkTerminateExecutorPort;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class ProcessInstanceBulkTerminateExecutorAdapter
    implements ProcessInstanceBulkTerminateExecutorPort {
  public BackgroundJobWorkerOutcome execute(UUID jobId, Map<String, Object> payload) {
    return BackgroundJobWorkerOutcome.empty();
  }
}

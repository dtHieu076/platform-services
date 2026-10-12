package com.workflowplatform.core.backgroundjob.integration.adapter;

import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobWorkerResultResponse;
import com.workflowplatform.core.backgroundjob.integration.ProcessInstanceBulkTerminateExecutorPort;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ProcessInstanceBulkTerminateExecutorAdapter
    implements ProcessInstanceBulkTerminateExecutorPort {

  @Override
  public BackgroundJobWorkerResultResponse execute(UUID jobId, Map<String, Object> payload) {
    // Code cũ giữ nguyên — placeholder
    return new BackgroundJobWorkerResultResponse(jobId, 0, 0, Map.of());
  }
}

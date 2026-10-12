package com.workflowplatform.core.backgroundjob.integration;

import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobWorkerResultResponse;
import java.util.Map;
import java.util.UUID;

public interface IncidentBulkRetryExecutorPort {

  BackgroundJobWorkerResultResponse execute(UUID jobId, Map<String, Object> payload);
}

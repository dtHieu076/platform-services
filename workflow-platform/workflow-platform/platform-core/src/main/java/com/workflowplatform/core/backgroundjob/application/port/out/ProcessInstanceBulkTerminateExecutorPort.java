package com.workflowplatform.core.backgroundjob.application.port.out;

import java.util.Map;
import java.util.UUID;

public interface ProcessInstanceBulkTerminateExecutorPort {
    BackgroundJobWorkerOutcome execute(UUID jobId, Map<String,Object> payload);
}

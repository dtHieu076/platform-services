package com.workflowplatform.core.backgroundjob.infrastructure.integration;

import com.workflowplatform.core.backgroundjob.application.port.out.IncidentBulkRetryExecutorPort;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobWorkerOutcome;
import java.util.Map;
import java.util.UUID;

public final class IncidentBulkRetryExecutorAdapter implements IncidentBulkRetryExecutorPort {
    public BackgroundJobWorkerOutcome execute(UUID jobId, Map<String,Object> payload) { return BackgroundJobWorkerOutcome.empty(); }
}

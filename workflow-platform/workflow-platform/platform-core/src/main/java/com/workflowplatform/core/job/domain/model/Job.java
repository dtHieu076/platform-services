package com.workflowplatform.core.job.domain.model;

import com.workflowplatform.core.job.domain.valueobject.ElementId;
import com.workflowplatform.core.job.domain.valueobject.ElementName;
import com.workflowplatform.core.job.domain.valueobject.JobErrorDetails;
import com.workflowplatform.core.job.domain.valueobject.JobErrorMessage;
import com.workflowplatform.core.job.domain.valueobject.JobId;
import com.workflowplatform.core.job.domain.valueobject.JobProcessingDuration;
import com.workflowplatform.core.job.domain.valueobject.JobRetryCount;
import com.workflowplatform.core.job.domain.valueobject.JobRetryRemaining;
import com.workflowplatform.core.job.domain.valueobject.JobStatus;
import com.workflowplatform.core.job.domain.valueobject.ProcessDefinitionId;
import com.workflowplatform.core.job.domain.valueobject.ProcessInstanceId;
import com.workflowplatform.core.job.domain.valueobject.ServiceId;
import com.workflowplatform.core.job.domain.valueobject.TopicId;
import com.workflowplatform.core.job.domain.valueobject.TopicName;
import com.workflowplatform.core.job.domain.valueobject.WorkerInstanceId;
import com.workflowplatform.core.job.domain.valueobject.ZeebeJobKey;
import java.time.Instant;
import java.util.Map;

public record Job(
    JobId id,
    ZeebeJobKey zeebeJobKey,
    TopicId topicId,
    TopicName topicName,
    ProcessDefinitionId processDefinitionId,
    ProcessInstanceId processInstanceId,
    String processKey,
    String businessKey,
    ElementId elementId,
    ElementName elementName,
    JobStatus status,
    ServiceId lockedByServiceId,
    WorkerInstanceId workerInstanceId,
    Instant lockExpiryTime,
    JobRetryCount retryCount,
    JobRetryRemaining retryRemaining,
    JobProcessingDuration processingDuration,
    JobErrorMessage errorMessage,
    JobErrorDetails errorDetails,
    Map<String, Object> variables,
    Instant createdAt,
    Instant completedAt) {

    public Job {
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}

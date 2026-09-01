package com.workflowplatform.core.jobgateway.application.port.out;

import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;
import com.workflowplatform.core.jobgateway.domain.model.JobGatewayCommandResult;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.LongPollTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.RetryBackoff;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.util.List;
import java.util.Map;

public interface JobCommandPort {
    List<ActivatedJob> fetch(List<TopicName> topicNames, MaxJobs maxJobs, JobTimeout jobTimeout, LongPollTimeout longPollTimeout);
    JobGatewayCommandResult complete(JobKey jobKey, Map<String, Object> variables);
    JobGatewayCommandResult fail(JobKey jobKey, String errorMessage, String errorDetails, RetryBackoff retryBackoff);
    JobGatewayCommandResult throwBpmnError(JobKey jobKey, String errorCode, String errorMessage, Map<String, Object> variables);
}

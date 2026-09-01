package com.workflowplatform.core.jobgateway.infrastructure.platform;

import com.workflowplatform.core.jobgateway.application.port.out.JobCommandPort;
import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;
import com.workflowplatform.core.jobgateway.domain.model.JobGatewayCommandResult;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.LongPollTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.RetryBackoff;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.time.Clock;
import java.util.List;
import java.util.Map;

public final class ZeebeJobCommandAdapter implements JobCommandPort {
    private final Clock clock;

    public ZeebeJobCommandAdapter(Clock clock) {
        this.clock = clock;
    }

    @Override
    public List<ActivatedJob> fetch(List<TopicName> topicNames, MaxJobs maxJobs, JobTimeout jobTimeout, LongPollTimeout longPollTimeout) {
        return List.of();
    }

    @Override
    public JobGatewayCommandResult complete(JobKey jobKey, Map<String, Object> variables) {
        return new JobGatewayCommandResult(jobKey, "completed", null, false, null, null, clock.instant());
    }

    @Override
    public JobGatewayCommandResult fail(JobKey jobKey, String errorMessage, String errorDetails, RetryBackoff retryBackoff) {
        return new JobGatewayCommandResult(jobKey, "failed", null, false, null, null, clock.instant());
    }

    @Override
    public JobGatewayCommandResult throwBpmnError(JobKey jobKey, String errorCode, String errorMessage, Map<String, Object> variables) {
        return new JobGatewayCommandResult(jobKey, "bpmn_error_thrown", null, false, null, errorCode, clock.instant());
    }
}

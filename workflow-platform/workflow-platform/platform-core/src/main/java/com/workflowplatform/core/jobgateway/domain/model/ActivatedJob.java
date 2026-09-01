package com.workflowplatform.core.jobgateway.domain.model;

import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ActivatedJob(
        JobKey jobKey,
        TopicName topicName,
        UUID processInstanceId,
        String processKey,
        String elementId,
        String elementName,
        Map<String, Object> variables,
        Instant deadline,
        Integer retryCount) {
    public ActivatedJob {
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}

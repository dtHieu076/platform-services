package com.workflowplatform.core.jobgateway.application.view;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ActivatedJobView(
        Long jobKey,
        String topicName,
        UUID processInstanceId,
        String processKey,
        String elementId,
        String elementName,
        Map<String, Object> variables,
        Instant deadline,
        Integer retryCount) {
    public ActivatedJobView {
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }
}

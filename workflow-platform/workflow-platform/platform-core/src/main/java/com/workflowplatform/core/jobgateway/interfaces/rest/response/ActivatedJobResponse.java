package com.workflowplatform.core.jobgateway.interfaces.rest.response;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ActivatedJobResponse(Long jobKey, String topicName, UUID processInstanceId, String processKey, String elementId,
        String elementName, Map<String, Object> variables, Instant deadline, Integer retryCount) {
}

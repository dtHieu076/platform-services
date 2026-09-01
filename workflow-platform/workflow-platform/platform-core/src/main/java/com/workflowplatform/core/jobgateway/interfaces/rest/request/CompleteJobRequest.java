package com.workflowplatform.core.jobgateway.interfaces.rest.request;

import java.util.Map;

public record CompleteJobRequest(String workerId, Map<String, Object> variables) {
}

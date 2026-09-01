package com.workflowplatform.core.jobgateway.interfaces.rest.request;

import java.util.Map;

public record ThrowBpmnErrorRequest(String workerId, String errorCode, String errorMessage, Map<String, Object> variables) {
}

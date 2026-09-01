package com.workflowplatform.core.jobgateway.interfaces.rest.response;

import java.time.Instant;

public record ThrowBpmnErrorResponse(Long jobKey, String status, String errorCode, Instant thrownAt) {
}

package com.workflowplatform.core.jobgateway.application.view;

import java.time.Instant;

public record ThrowBpmnErrorView(Long jobKey, String status, String errorCode, Instant thrownAt) {
}

package com.workflowplatform.core.jobgateway.interfaces.rest.request;

import java.util.List;
import java.util.Map;

public record RegisterWorkerRequest(String workerId, List<String> topicNames, Integer maxJobs, Long jobTimeoutMs, Map<String, Object> metadata) {
}

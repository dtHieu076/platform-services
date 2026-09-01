package com.workflowplatform.core.jobgateway.interfaces.rest.request;

import java.util.List;

public record FetchJobsRequest(String workerId, List<String> topicNames, Integer maxJobs, Long jobTimeoutMs, Long longPollMs) {
}

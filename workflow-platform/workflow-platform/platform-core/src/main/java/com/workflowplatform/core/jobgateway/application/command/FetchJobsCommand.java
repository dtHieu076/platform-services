package com.workflowplatform.core.jobgateway.application.command;

import java.util.List;

public record FetchJobsCommand(
        String apiKey,
        String environment,
        String workerId,
        List<String> topicNames,
        Integer maxJobs,
        Long jobTimeoutMs,
        Long longPollMs) {
    public FetchJobsCommand {
        topicNames = topicNames == null ? List.of() : List.copyOf(topicNames);
    }
}

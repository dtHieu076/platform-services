package com.workflowplatform.core.jobgateway.application.command;

import java.util.List;
import java.util.Map;

public record RegisterWorkerCommand(
        String apiKey,
        String environment,
        String workerId,
        List<String> topicNames,
        Integer maxJobs,
        Long jobTimeoutMs,
        Map<String, Object> metadata) {
    public RegisterWorkerCommand {
        topicNames = topicNames == null ? List.of() : List.copyOf(topicNames);
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}

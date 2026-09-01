package com.workflowplatform.core.jobgateway.application.command;

import java.util.List;
import java.util.Map;

public record HeartbeatCommand(
        String apiKey,
        String environment,
        String workerId,
        List<Long> activeJobKeys,
        Map<String, Object> metadata) {
    public HeartbeatCommand {
        activeJobKeys = activeJobKeys == null ? List.of() : List.copyOf(activeJobKeys);
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}

package com.workflowplatform.core.systemconfig.application.result;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SystemConfigUpdateResult(
        List<String> updatedKeys,
        ConnectionTestResult connectionTestResult,
        UUID updatedBy,
        Instant updatedAt) {
    public SystemConfigUpdateResult {
        updatedKeys = updatedKeys == null ? List.of() : List.copyOf(updatedKeys);
    }

    public record ConnectionTestResult(
            boolean required,
            boolean success,
            Integer latencyMs,
            String error) {
    }
}

package com.workflowplatform.core.backgroundjob.application.port.out;

import java.util.Map;

public record BackgroundJobWorkerOutcome(int affectedCount, int failedCount, Map<String,Object> result) {
    public static BackgroundJobWorkerOutcome empty() { return new BackgroundJobWorkerOutcome(0, 0, Map.of()); }
}

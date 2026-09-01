package com.workflowplatform.core.worker.domain.valueobject;

import java.util.Map;

public record WorkerMetadata(Map<String, Object> values) {
    public WorkerMetadata {
        values = values == null ? Map.of() : Map.copyOf(values);
    }
    public static WorkerMetadata of(Map<String, Object> values) { return new WorkerMetadata(values); }
}

package com.workflowplatform.core.backgroundjob.domain.valueobject;

public record JobProgress(int processedCount) {

    public JobProgress {
        if (processedCount < 0)
            throw new IllegalArgumentException("Processed count must not be negative");
    }

    public JobProgress increment() {
        return new JobProgress(processedCount + 1);
    }
}
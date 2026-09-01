package com.workflowplatform.core.backgroundjob.domain.policy;

public final class BackgroundJobCancellationPolicy {
    public void validate(String status) { if ("completed".equals(status) || "failed".equals(status) || "cancelled".equals(status)) throw new IllegalStateException("JOB_ALREADY_FINISHED"); }
}

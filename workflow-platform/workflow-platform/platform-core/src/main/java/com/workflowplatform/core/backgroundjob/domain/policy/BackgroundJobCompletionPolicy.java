package com.workflowplatform.core.backgroundjob.domain.policy;

public final class BackgroundJobCompletionPolicy {
    public void validate(String status) { if (!"running".equals(status)) throw new IllegalStateException("JOB_NOT_RUNNING"); }
}

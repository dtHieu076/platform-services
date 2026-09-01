package com.workflowplatform.core.backgroundjob.domain.policy;

public final class BackgroundJobCreationPolicy {
    public void validate(String jobType) { if (jobType == null || jobType.isBlank()) throw new IllegalArgumentException("JOB_TYPE_REQUIRED"); }
}

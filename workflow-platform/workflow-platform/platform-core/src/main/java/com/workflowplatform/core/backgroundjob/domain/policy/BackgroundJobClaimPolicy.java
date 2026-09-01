package com.workflowplatform.core.backgroundjob.domain.policy;

public final class BackgroundJobClaimPolicy {
    public void validate(String status) { if (!"queued".equals(status)) throw new IllegalStateException("JOB_NOT_QUEUED"); }
}

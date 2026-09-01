package com.workflowplatform.core.jobgateway.domain.policy;

import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;

public final class WorkerFetchPolicy {
    public MaxJobs normalizeMaxJobs(Integer requestedMaxJobs) {
        return MaxJobs.of(requestedMaxJobs);
    }
}

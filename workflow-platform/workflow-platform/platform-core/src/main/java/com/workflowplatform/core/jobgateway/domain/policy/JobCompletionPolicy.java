package com.workflowplatform.core.jobgateway.domain.policy;

import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.WorkerId;

public final class JobCompletionPolicy {
    public void validate(JobKey jobKey, WorkerId workerId) {
        if (jobKey == null || workerId == null) {
            throw new IllegalArgumentException("jobKey and workerId are required");
        }
    }
}

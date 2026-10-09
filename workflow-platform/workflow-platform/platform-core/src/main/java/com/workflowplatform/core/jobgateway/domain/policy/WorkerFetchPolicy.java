package com.workflowplatform.core.jobgateway.domain.policy;

import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import org.springframework.stereotype.Component;

@Component
public final class WorkerFetchPolicy {
  public MaxJobs normalizeMaxJobs(Integer requestedMaxJobs) {
    return MaxJobs.of(requestedMaxJobs);
  }
}

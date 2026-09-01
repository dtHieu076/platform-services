package com.workflowplatform.core.jobgateway.domain.policy;

import com.workflowplatform.core.jobgateway.domain.model.WorkerTopicGrant;
import java.util.List;

public final class WorkerAuthorizationPolicy {
    public void requireAtLeastOneGrantedTopic(List<WorkerTopicGrant> grants) {
        boolean hasGrantedTopic = grants != null && grants.stream().anyMatch(WorkerTopicGrant::granted);
        if (!hasGrantedTopic) {
            throw new IllegalStateException("worker has no granted topic");
        }
    }
}

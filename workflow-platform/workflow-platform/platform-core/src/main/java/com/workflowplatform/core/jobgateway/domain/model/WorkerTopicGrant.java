package com.workflowplatform.core.jobgateway.domain.model;

import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;

public record WorkerTopicGrant(TopicName topicName, boolean granted, String reason) {
    public static WorkerTopicGrant granted(TopicName topicName) {
        return new WorkerTopicGrant(topicName, true, null);
    }

    public static WorkerTopicGrant rejected(TopicName topicName, String reason) {
        return new WorkerTopicGrant(topicName, false, reason);
    }
}

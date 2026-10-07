package com.workflowplatform.core.jobgateway.domain.model;

import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicRejectionReason;
import java.util.Objects;

public record WorkerTopicGrant(TopicName topicName, boolean granted, TopicRejectionReason reason) {

  public WorkerTopicGrant {
    Objects.requireNonNull(topicName, "topicName must not be null");
    if (granted && reason != null) {
      throw new IllegalArgumentException("granted=true must not carry a rejection reason");
    }
    if (!granted && reason == null) {
      throw new IllegalArgumentException("granted=false must carry a rejection reason");
    }
  }

  public static WorkerTopicGrant granted(TopicName topicName) {
    return new WorkerTopicGrant(topicName, true, null);
  }

  public static WorkerTopicGrant rejected(TopicName topicName, TopicRejectionReason reason) {
    return new WorkerTopicGrant(topicName, false, reason);
  }
}

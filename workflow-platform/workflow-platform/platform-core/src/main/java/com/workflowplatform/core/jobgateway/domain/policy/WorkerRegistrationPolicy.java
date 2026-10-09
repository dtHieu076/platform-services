package com.workflowplatform.core.jobgateway.domain.policy;

import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public final class WorkerRegistrationPolicy {
  public void validateTopics(List<TopicName> topics) {
    if (topics == null || topics.isEmpty()) {
      throw new IllegalArgumentException("at least one topic is required");
    }
  }
}

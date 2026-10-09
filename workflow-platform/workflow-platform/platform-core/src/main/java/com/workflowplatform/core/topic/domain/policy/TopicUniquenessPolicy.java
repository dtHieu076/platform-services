package com.workflowplatform.core.topic.domain.policy;

import org.springframework.stereotype.Component;

@Component
public final class TopicUniquenessPolicy {
  public void validateUnique(boolean exists) {
    if (exists) {
      throw new IllegalStateException("TOPIC_NAME_ALREADY_EXISTS");
    }
  }
}
